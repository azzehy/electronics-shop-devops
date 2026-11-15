package ms.ensaj.commande.service;

import lombok.RequiredArgsConstructor;
import ms.ensaj.commande.dto.ArticleLigneCommandeDto;
import ms.ensaj.commande.dto.CatalogueReponse;
import ms.ensaj.commande.dto.CommandeRequest;
import ms.ensaj.commande.kafka.CommandeEtablieEvent;
import ms.ensaj.commande.model.ArticleLigneCommande;
import ms.ensaj.commande.model.Commande;
import ms.ensaj.commande.repository.CommandeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

@Transactional
@Service
public class CommandeService {
    private final CommandeRepository commandeRepository;
    private final WebClient.Builder webClientBuilder;
    private final KafkaTemplate<String, CommandeEtablieEvent> kafkaTemplate;
    private static final Logger log =
            LoggerFactory.getLogger(CommandeService.class);

    public CommandeService(CommandeRepository commandeRepository,
                           WebClient.Builder webClientBuilder, KafkaTemplate<String, CommandeEtablieEvent> kafkaTemplate) {
        this.commandeRepository = commandeRepository;
        this.webClientBuilder = webClientBuilder;
        this.kafkaTemplate = kafkaTemplate;
    }

    public void etablirCommande(CommandeRequest commandeRequest){
        Commande commande = new Commande();
        commande.setNumCommande(UUID.randomUUID().toString());

        // Mapping de articleLigneCommandeDto vers ArticleLigneCommande
        List<ArticleLigneCommande> articleLigneCommande =
                commandeRequest.getArticleLigneCommandeDtoList()
                        .stream()
                        .map(this::mapDto)
                        .toList();
        commande.setArticleLigneCommande(articleLigneCommande);

        // Récupérer les articles de la ligne de commande
        List<String> skuCodes = commande.getArticleLigneCommande()
                .stream()
                .map(ArticleLigneCommande::getSkucode)
                .toList();


        // Appeler le service catalogue pour vérifier l'existence de produit
        /*CatalogueReponse[] catalogueReponsesArray = webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/catalogue")
                        .queryParam("skuCode", skuCodes)
                        .build()
                )
                .retrieve()
                .bodyToMono(CatalogueReponse[].class)
                .block();*/

        CatalogueReponse[] catalogueReponsesArray = webClientBuilder.build().get()
                .uri("http://service-catalogue/api/catalogue",
                        uriBuilder -> uriBuilder
                                .queryParam("skuCode", skuCodes)
                                .build()
                )
                .retrieve()
                .bodyToMono(CatalogueReponse[].class)
                .block();

        boolean tousProduitEnStock = Arrays.stream(catalogueReponsesArray)
                .allMatch(CatalogueReponse::getEstEnStock);

        if(tousProduitEnStock){
            commandeRepository.save(commande);

            CommandeEtablieEvent event = new CommandeEtablieEvent(
                    commande.getNumCommande(),
                    commandeRequest.getNom(),
                    commandeRequest.getPrenom(),
                    commandeRequest.getEmail()
            );

            kafkaTemplate.send("commande_etablie", event);
            log.info("Commande envoyée à Kafka : {}", event);

        } else {
            throw new IllegalArgumentException("Produit n'existe pas en stock");
        }
    }

    private ArticleLigneCommande mapDto(ArticleLigneCommandeDto articleLigneCommandeDto) {
        ArticleLigneCommande articleLigneCommande = new ArticleLigneCommande();
        articleLigneCommande.setId(articleLigneCommandeDto.getId());
        articleLigneCommande.setPrix(articleLigneCommandeDto.getPrix());
        articleLigneCommande.setSkucode(articleLigneCommandeDto.getSkucode());
        articleLigneCommande.setQuantite(articleLigneCommandeDto.getQuantite());
        return articleLigneCommande;
    }
}