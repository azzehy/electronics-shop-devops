package ms.ensaj.commande.service;

import ms.ensaj.commande.client.CatalogueClient;
import ms.ensaj.commande.client.ProduitClient;
import ms.ensaj.commande.dto.CommandeReponse;
import ms.ensaj.commande.dto.CommandeRequest;
import ms.ensaj.commande.exception.ProduitInconnuException;
import ms.ensaj.commande.kafka.CommandeEtablieEvent;
import ms.ensaj.commande.model.ArticleLigneCommande;
import ms.ensaj.commande.model.Commande;
import ms.ensaj.commande.repository.CommandeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class CommandeService {

    private static final Logger log = LoggerFactory.getLogger(CommandeService.class);

    private final CommandeRepository commandeRepository;
    private final CatalogueClient catalogueClient;
    private final ProduitClient produitClient;
    private final KafkaTemplate<String, CommandeEtablieEvent> kafkaTemplate;

    public CommandeService(CommandeRepository commandeRepository,
                           CatalogueClient catalogueClient,
                           ProduitClient produitClient,
                           KafkaTemplate<String, CommandeEtablieEvent> kafkaTemplate) {
        this.commandeRepository = commandeRepository;
        this.catalogueClient = catalogueClient;
        this.produitClient = produitClient;
        this.kafkaTemplate = kafkaTemplate;
    }

    /**
     * 1. read the real prices from Produit                   -> unknown product 409 / Produit down 503
     * 2. reserve the stock in Catalogue (all lines or none)  -> 409 / 503 stop here: nothing saved
     * 3. save the order                                      -> if this fails, give the stock back
     * 4. publish the event (Notification sends the e-mail)
     *
     * Prices first: it needs no compensation (reading changes nothing), so an unknown product
     * or a Produit outage is refused before any stock is taken.
     *
     * No @Transactional around it all: a database transaction cannot include a call to another
     * service. Instead, step 2 has a "compensation" (release the stock): the saga pattern, small.
     */
    public CommandeReponse etablirCommande(CommandeRequest request) {
        String numCommande = UUID.randomUUID().toString();

        List<String> skuCodes = request.getArticleLigneCommandeDtoList().stream()
                .map(dto -> dto.getSkuCode())
                .distinct()
                .toList();
        Map<String, BigDecimal> prix = produitClient.prix(skuCodes);
        List<String> inconnus = skuCodes.stream().filter(sku -> !prix.containsKey(sku)).toList();
        if (!inconnus.isEmpty()) {
            throw new ProduitInconnuException(inconnus);
        }

        // The price stored with each line is the server's, never the one the browser sent.
        List<ArticleLigneCommande> lignes = request.getArticleLigneCommandeDtoList().stream()
                .map(dto -> new ArticleLigneCommande(dto.getSkuCode(), prix.get(dto.getSkuCode()), dto.getQuantite()))
                .toList();
        BigDecimal total = lignes.stream()
                .map(l -> l.getPrix().multiply(BigDecimal.valueOf(l.getQuantite())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        catalogueClient.reserver(numCommande, lignes);

        try {
            commandeRepository.save(new Commande(numCommande, lignes));
        } catch (RuntimeException e) {
            log.error("Order {} could not be saved, releasing its stock", numCommande, e);
            catalogueClient.liberer(numCommande);
            throw e;
        }

        CommandeEtablieEvent event = new CommandeEtablieEvent(
                numCommande, request.getNom(), request.getPrenom(), request.getEmail());
        kafkaTemplate.send("commande_etablie", event);
        log.info("Commande envoyée à Kafka : {}", numCommande);

        return new CommandeReponse(numCommande, total, "Commande établie avec succès");
    }
}
