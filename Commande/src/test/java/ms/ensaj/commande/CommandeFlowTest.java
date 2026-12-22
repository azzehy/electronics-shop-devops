package ms.ensaj.commande;

import com.sun.net.httpserver.HttpServer;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import ms.ensaj.commande.kafka.CommandeEtablieEvent;
import ms.ensaj.commande.repository.CommandeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;

/**
 * The order flow through real HTTP, a real MySQL, and a FAKE Catalogue + Produit whose answers
 * each test chooses (prices, 200 / 409 / 500). The stock rules themselves are tested in the Catalogue module;
 * here we test what Commande does with each answer.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Testcontainers
class CommandeFlowTest {

    @Container
    @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

    // ----- fake Catalogue: a tiny HTTP server built into the JDK -----
    static final HttpServer catalogue;
    static volatile int statutReservation;
    static volatile String corpsReponse;
    static final List<String> appels = new CopyOnWriteArrayList<>();   // "path body" of each Catalogue call
    // ----- fake Produit: the server-side prices -----
    static final Map<String, String> prixProduits = new ConcurrentHashMap<>();
    static volatile int statutProduit;

    static {
        try {
            catalogue = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        catalogue.createContext("/api/catalogue", exchange -> {
            String path = exchange.getRequestURI().getPath();
            appels.add(path + " " + new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            int statut = path.endsWith("/liberation") ? 200 : statutReservation;
            byte[] corps = corpsReponse.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(statut, corps.length == 0 ? -1 : corps.length);
            if (corps.length > 0) {
                exchange.getResponseBody().write(corps);
            }
            exchange.close();
        });
        catalogue.createContext("/api/produit", exchange -> {
            String query = exchange.getRequestURI().getQuery();
            List<String> ids = query == null ? List.of() : java.util.Arrays.stream(query.split("&"))
                    .filter(param -> param.startsWith("id="))
                    .map(param -> param.substring(3))
                    .toList();
            String json = ids.stream()
                    .filter(prixProduits::containsKey)
                    .map(id -> "{\"id\":\"" + id + "\",\"libelle\":\"x\",\"prix\":" + prixProduits.get(id) + "}")
                    .collect(Collectors.joining(",", "[", "]"));
            byte[] corps = (statutProduit == 200 ? json : "").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(statutProduit, corps.length == 0 ? -1 : corps.length);
            if (corps.length > 0) {
                exchange.getResponseBody().write(corps);
            }
            exchange.close();
        });
        catalogue.start();
    }

    /** "service-catalogue" is normally found through Eureka; in tests it points at the fake. */
    @DynamicPropertySource
    static void catalogueFactice(DynamicPropertyRegistry registry) {
        registry.add("spring.cloud.discovery.client.simple.instances.service-catalogue[0].uri",
                () -> "http://localhost:" + catalogue.getAddress().getPort());
        registry.add("spring.cloud.discovery.client.simple.instances.produit[0].uri",
                () -> "http://localhost:" + catalogue.getAddress().getPort());
        // A second instance that is gone, as during a rolling update (nothing listens on port 1):
        // every test here also proves that Commande moves on to the instance that answers.
        registry.add("spring.cloud.discovery.client.simple.instances.service-catalogue[1].uri", () -> "http://localhost:1");
        registry.add("spring.cloud.discovery.client.simple.instances.produit[1].uri", () -> "http://localhost:1");
    }

    @MockitoBean
    KafkaTemplate<String, CommandeEtablieEvent> kafka;

    @Autowired CommandeRepository commandes;
    @Autowired JdbcTemplate jdbc;
    @Autowired CircuitBreakerRegistry disjoncteurs;

    @Value("${local.server.port}")
    int port;

    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void reinitialiser() {
        statutReservation = 200;
        corpsReponse = "";
        appels.clear();
        statutProduit = 200;
        prixProduits.clear();
        prixProduits.put("p1", "999.0");   // the real price, on the server
        commandes.deleteAll();
        disjoncteurs.circuitBreaker("catalogue").reset();
        disjoncteurs.circuitBreaker("produit").reset();
    }

    private HttpResponse<String> commander(String articlesJson) throws Exception {
        String json = "{\"nom\":\"Doe\",\"prenom\":\"Jane\",\"email\":\"jane@shop.test\","
                + "\"articleLigneCommandeDtoList\":" + articlesJson + "}";
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/commande"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    // The browser claims a price of 1. The real price is 999: the server must ignore the claim.
    private static final String UN_ARTICLE = "[{\"skuCode\":\"p1\",\"prix\":1,\"quantite\":2}]";

    // ---------- success ----------

    @Test
    void commandeReussie() throws Exception {
        HttpResponse<String> reponse = commander(UN_ARTICLE);

        assertThat(reponse.statusCode()).isEqualTo(201);
        assertThat(reponse.body()).contains("numCommande", "\"total\":1998");   // 2 x 999, not 2 x 1
        assertThat(commandes.count()).isEqualTo(1);
        // the SKU reached the database (it used to be lost: "skuCode" vs "skucode")
        assertThat(jdbc.queryForObject("select skucode from t_article_commande", String.class)).isEqualTo("p1");
        // ...and Catalogue was asked for the right product and quantity
        assertThat(appels).singleElement().asString()
                .startsWith("/api/catalogue/reservations ")
                .contains("\"skuCode\":\"p1\"", "\"quantite\":2");
        verify(kafka).send(eq("commande_etablie"), any(CommandeEtablieEvent.class));
    }

    // ---------- prices ----------

    @Test
    void lePrixEnregistreEstCeluiDuServeurPasCeluiDuNavigateur() throws Exception {
        assertThat(commander(UN_ARTICLE).statusCode()).isEqualTo(201);
        assertThat(jdbc.queryForObject("select prix from t_article_commande", BigDecimal.class))
                .isEqualByComparingTo("999");
    }

    @Test
    void produitInconnuRepond409SansToucherAuStock() throws Exception {
        HttpResponse<String> reponse = commander("[{\"skuCode\":\"fantome\",\"quantite\":1}]");

        assertThat(reponse.statusCode()).isEqualTo(409);
        assertThat(reponse.body()).contains("Produit inconnu", "\"skuCodes\":[\"fantome\"]");
        assertThat(appels).isEmpty();   // prices are checked before any stock is reserved
        assertThat(commandes.count()).isZero();
    }

    @Test
    void produitEnPanneRepond503SansToucherAuStock() throws Exception {
        statutProduit = 500;

        assertThat(commander(UN_ARTICLE).statusCode()).isEqualTo(503);
        assertThat(appels).isEmpty();
        assertThat(commandes.count()).isZero();
        verify(kafka, never()).send(anyString(), any());
    }

    // ---------- stock refused ----------

    @Test
    void stockInsuffisantRepond409EtNeSauvegardeRien() throws Exception {
        statutReservation = 409;
        corpsReponse = "{\"title\":\"Stock insuffisant\",\"skuCodes\":[\"p1\"]}";

        HttpResponse<String> reponse = commander(UN_ARTICLE);

        assertThat(reponse.statusCode()).isEqualTo(409);
        assertThat(reponse.body()).contains("\"skuCodes\":[\"p1\"]");   // the UI can name the product
        assertThat(commandes.count()).isZero();
        verify(kafka, never()).send(anyString(), any());   // no "order confirmed" e-mail
    }

    @Test
    void lesRefusDeStockNOuvrentPasLeDisjoncteur() throws Exception {
        statutReservation = 409;
        corpsReponse = "{\"skuCodes\":[\"p1\"]}";
        for (int i = 0; i < 8; i++) {
            assertThat(commander(UN_ARTICLE).statusCode()).isEqualTo(409);
        }
        // sold-out products are a normal answer, not a broken Catalogue
        assertThat(disjoncteurs.circuitBreaker("catalogue").getState()).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    // ---------- Catalogue down ----------

    @Test
    void catalogueEnPanneRepond503() throws Exception {
        statutReservation = 500;

        HttpResponse<String> reponse = commander(UN_ARTICLE);

        assertThat(reponse.statusCode()).isEqualTo(503);
        assertThat(commandes.count()).isZero();
        verify(kafka, never()).send(anyString(), any());
    }

    @Test
    void disjoncteurOuvertRepond503SansAppelerCatalogue() throws Exception {
        statutReservation = 500;
        for (int i = 0; i < 5; i++) {   // minimum-number-of-calls = 5, all failing
            assertThat(commander(UN_ARTICLE).statusCode()).isEqualTo(503);
        }
        assertThat(disjoncteurs.circuitBreaker("catalogue").getState()).isEqualTo(CircuitBreaker.State.OPEN);

        appels.clear();
        assertThat(commander(UN_ARTICLE).statusCode()).isEqualTo(503);
        assertThat(appels).isEmpty();   // rejected at once, Catalogue left alone to recover
    }

    // ---------- invalid input: 400, Catalogue never called ----------

    @Test
    void commandeVideRepond400() throws Exception {
        assertThat(commander("[]").statusCode()).isEqualTo(400);
        assertThat(appels).isEmpty();
    }

    @Test
    void quantiteInferieureAUnRepond400() throws Exception {
        assertThat(commander("[{\"skuCode\":\"p1\",\"prix\":100,\"quantite\":0}]").statusCode()).isEqualTo(400);
        assertThat(commander("[{\"skuCode\":\"p1\",\"prix\":100,\"quantite\":-3}]").statusCode()).isEqualTo(400);
        assertThat(appels).isEmpty();
    }

    @Test
    void ancienNomDeChampSkucodeRepond400() throws Exception {
        // Regression: this lowercase name used to be the only one accepted, so the frontend's
        // "skuCode" was dropped. Now a missing skuCode is an error instead of a silent null.
        assertThat(commander("[{\"skucode\":\"p1\",\"prix\":100,\"quantite\":1}]").statusCode()).isEqualTo(400);
        assertThat(appels).isEmpty();
    }
}
