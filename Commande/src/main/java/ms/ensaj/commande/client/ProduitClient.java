package ms.ensaj.commande.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import ms.ensaj.commande.exception.ProduitIndisponibleException;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collection;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Reads the real prices from the Produit service ("produit" is resolved through Eureka).
 * The browser's prices are never trusted: anyone can edit a request in the dev tools.
 */
@Component
public class ProduitClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(3);

    private final WebClient webClient;

    public ProduitClient(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.build();
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Produit(String id, BigDecimal prix) {}

    /**
     * Price of each requested product that exists. Unknown ids are simply absent from the map:
     * the caller decides what that means (here: the order is refused).
     * Produit down, timeout, 5xx -> ProduitIndisponibleException (503), counted by the breaker.
     */
    @CircuitBreaker(name = "produit")
    public Map<String, BigDecimal> prix(Collection<String> ids) {
        try {
            Produit[] produits = webClient.get()
                    .uri("http://produit/api/produit", uri -> uri.queryParam("id", ids.toArray()).build())
                    .retrieve()
                    .bodyToMono(Produit[].class)
                    .block(TIMEOUT);
            return Arrays.stream(produits == null ? new Produit[0] : produits)
                    .filter(p -> p.prix() != null)
                    .collect(Collectors.toMap(Produit::id, Produit::prix));
        } catch (RuntimeException e) {
            throw new ProduitIndisponibleException(e);
        }
    }
}
