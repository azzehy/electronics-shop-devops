package ms.ensaj.commande.service;

import ms.ensaj.commande.client.CatalogueClient;
import ms.ensaj.commande.dto.ArticleLigneCommandeDto;
import ms.ensaj.commande.dto.CommandeReponse;
import ms.ensaj.commande.dto.CommandeRequest;
import ms.ensaj.commande.kafka.CommandeEtablieEvent;
import ms.ensaj.commande.model.ArticleLigneCommande;
import ms.ensaj.commande.model.Commande;
import ms.ensaj.commande.repository.CommandeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

@Service
public class CommandeService {

    private static final Logger log = LoggerFactory.getLogger(CommandeService.class);

    private final CommandeRepository commandeRepository;
    private final CatalogueClient catalogueClient;
    private final KafkaTemplate<String, CommandeEtablieEvent> kafkaTemplate;

    public CommandeService(CommandeRepository commandeRepository,
                           CatalogueClient catalogueClient,
                           KafkaTemplate<String, CommandeEtablieEvent> kafkaTemplate) {
        this.commandeRepository = commandeRepository;
        this.catalogueClient = catalogueClient;
        this.kafkaTemplate = kafkaTemplate;
    }

    /**
     * 1. reserve the stock in Catalogue (all lines or none)  -> 409 / 503 stop here: nothing saved
     * 2. save the order                                      -> if this fails, give the stock back
     * 3. publish the event (Notification sends the e-mail)
     *
     * No @Transactional around it all: a database transaction cannot include a call to another
     * service. Instead, step 2 has a "compensation" (release the stock): the saga pattern, small.
     */
    public CommandeReponse etablirCommande(CommandeRequest request) {
        String numCommande = UUID.randomUUID().toString();
        List<ArticleLigneCommande> lignes = request.getArticleLigneCommandeDtoList().stream()
                .map(this::versLigne)
                .toList();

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

        return new CommandeReponse(numCommande, "Commande établie avec succès");
    }

    private ArticleLigneCommande versLigne(ArticleLigneCommandeDto dto) {
        return new ArticleLigneCommande(dto.getSkuCode(), dto.getPrix(), dto.getQuantite());
    }
}
