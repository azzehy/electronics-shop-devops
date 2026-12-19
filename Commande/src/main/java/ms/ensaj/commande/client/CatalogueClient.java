package ms.ensaj.commande.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import ms.ensaj.commande.exception.CatalogueIndisponibleException;
import ms.ensaj.commande.exception.StockInsuffisantException;
import ms.ensaj.commande.model.ArticleLigneCommande;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.List;

/**
 * Talks to the Catalogue service ("service-catalogue" is resolved through Eureka by the
 * @LoadBalanced WebClient.Builder).
 */
@Component
public class CatalogueClient {

    private static final Logger log = LoggerFactory.getLogger(CatalogueClient.class);
    private static final String CATALOGUE = "http://service-catalogue/api/catalogue";
    // Never let a slow Catalogue hold the user's request (and a server thread) forever.
    private static final Duration TIMEOUT = Duration.ofSeconds(3);

    private final WebClient webClient;

    public CatalogueClient(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    record Article(String skuCode, int quantite) {}
    record Reservation(String numCommande, List<Article> articles) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Refus(List<String> skuCodes) {}

    /**
     * Reserves all the lines, or throws:
     *   StockInsuffisantException      (409) - a business answer, NOT a failure of Catalogue:
     *                                          the circuit breaker is configured to ignore it
     *   CatalogueIndisponibleException (503) - connection refused, timeout, 5xx: counts as a failure
     * When too many calls fail, the circuit breaker opens and rejects calls at once
     * (CallNotPermittedException, also answered with 503) instead of waiting for timeouts.
     */
    @CircuitBreaker(name = "catalogue")
    public void reserver(String numCommande, List<ArticleLigneCommande> lignes) {
        Reservation reservation = new Reservation(numCommande,
                lignes.stream().map(l -> new Article(l.getSkuCode(), l.getQuantite())).toList());
        try {
            webClient.post()
                    .uri(CATALOGUE + "/reservations")
                    .bodyValue(reservation)
                    .retrieve()
                    .onStatus(status -> status.value() == 409, response -> response.bodyToMono(Refus.class)
                            .map(refus -> (Throwable) new StockInsuffisantException(
                                    refus.skuCodes() == null ? List.of() : refus.skuCodes()))
                            .defaultIfEmpty(new StockInsuffisantException(List.of())))
                    .toBodilessEntity()
                    .block(TIMEOUT);
        } catch (StockInsuffisantException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new CatalogueIndisponibleException(e);
        }
    }

    /**
     * Gives the stock of an order back. Best effort: if it fails, we log it loudly so the units
     * can be released by hand (the call is idempotent, so retrying it later is safe).
     */
    public void liberer(String numCommande) {
        try {
            webClient.post()
                    .uri(CATALOGUE + "/reservations/{numCommande}/liberation", numCommande)
                    .retrieve()
                    .toBodilessEntity()
                    .block(TIMEOUT);
        } catch (RuntimeException e) {
            log.error("Stock NOT released for order {}: release it manually (POST /api/catalogue/reservations/{}/liberation)",
                    numCommande, numCommande, e);
        }
    }
}
