package ms.ensaj.catalogue;

import ms.ensaj.catalogue.dto.ArticleReservation;
import ms.ensaj.catalogue.dto.ReservationRequest;
import ms.ensaj.catalogue.exception.StockInsuffisantException;
import ms.ensaj.catalogue.model.Catalogue;
import ms.ensaj.catalogue.repository.CatalogueRepository;
import ms.ensaj.catalogue.repository.StockReservationRepository;
import ms.ensaj.catalogue.service.CatalogueService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * The stock rules, against a real MySQL: the "no overselling" guarantee comes from
 * MySQL row locks, so an in-memory fake could not prove it.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Testcontainers
class StockReservationTest {

    @Container
    @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

    @Autowired CatalogueService service;
    @Autowired CatalogueRepository stocks;
    @Autowired StockReservationRepository reservations;

    @Value("${local.server.port}")
    int port;

    private final HttpClient http = HttpClient.newHttpClient();

    @BeforeEach
    void viderLaBase() {
        reservations.deleteAll();
        stocks.deleteAll();
    }

    private void stock(String sku, int quantite) {
        stocks.save(new Catalogue(sku, quantite));
    }

    private int quantite(String sku) {
        return stocks.findBySkuCode(sku).orElseThrow().getQuantite();
    }

    private static ReservationRequest commande(String num, ArticleReservation... articles) {
        return new ReservationRequest(num, List.of(articles));
    }

    private static ArticleReservation article(String sku, int quantite) {
        return new ArticleReservation(sku, quantite);
    }

    private static List<String> skuCodesManquants(Throwable e) {
        return ((StockInsuffisantException) e).getSkuCodes();
    }

    private HttpResponse<String> post(String path, String json) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.ofString());
    }

    // ---------- the scenarios ----------

    @Test
    void reservationReussieRetireLeStock() {
        stock("p1", 5);
        service.reserver(commande("c1", article("p1", 2)));
        assertThat(quantite("p1")).isEqualTo(3);
    }

    @Test
    void stockInsuffisantNeRetireRien() {
        stock("p1", 1);
        assertThatThrownBy(() -> service.reserver(commande("c1", article("p1", 2))))
                .isInstanceOf(StockInsuffisantException.class)
                .satisfies(e -> assertThat(skuCodesManquants(e)).containsExactly("p1"));
        assertThat(quantite("p1")).isEqualTo(1);
        assertThat(reservations.count()).isZero();   // the reservation rows were rolled back too
    }

    @Test
    void produitInconnuEstRefuse() {
        // The original bug: an unknown product came back as an empty list = "everything in stock".
        assertThatThrownBy(() -> service.reserver(commande("c1", article("inconnu", 1))))
                .isInstanceOf(StockInsuffisantException.class)
                .satisfies(e -> assertThat(skuCodesManquants(e)).containsExactly("inconnu"));
    }

    @Test
    void unArticleIndisponibleBloqueTouteLaCommande() {
        stock("p1", 5);
        stock("p2", 0);
        assertThatThrownBy(() -> service.reserver(commande("c1", article("p1", 1), article("p2", 1))))
                .isInstanceOf(StockInsuffisantException.class)
                .satisfies(e -> assertThat(skuCodesManquants(e)).containsExactly("p2"));
        assertThat(quantite("p1")).isEqualTo(5);   // all or nothing: p1 was given back
    }

    @Test
    void lignesEnDoubleSontAdditionnees() {
        stock("p1", 1);
        // 2 lines of 1 = 2 units: must be refused, not accepted line by line
        assertThatThrownBy(() -> service.reserver(commande("c1", article("p1", 1), article("p1", 1))))
                .isInstanceOf(StockInsuffisantException.class);
        assertThat(quantite("p1")).isEqualTo(1);
    }

    @Test
    void deuxCommandesSimultaneesPourLeDernierExemplaire() throws Exception {
        stock("p1", 1);
        CountDownLatch depart = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            List<Future<Boolean>> resultats = List.of("cA", "cB").stream()
                    .map(num -> pool.submit(() -> {
                        depart.await();   // both threads start at the same moment
                        try {
                            service.reserver(commande(num, article("p1", 1)));
                            return true;
                        } catch (StockInsuffisantException e) {
                            return false;
                        }
                    }))
                    .toList();
            depart.countDown();

            long gagnants = 0;
            for (Future<Boolean> r : resultats) {
                if (r.get()) gagnants++;
            }
            assertThat(gagnants).isEqualTo(1);       // exactly one order gets the last unit
            assertThat(quantite("p1")).isZero();      // never negative
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void unProduitNePeutAvoirQuUneLigneDeStock() {
        stocks.saveAndFlush(new Catalogue("p1", 1));
        // enforced by MySQL itself (unique index), not only by the Java code
        assertThatThrownBy(() -> stocks.saveAndFlush(new Catalogue("p1", 2)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    // ---------- idempotency ----------

    @Test
    void reserverDeuxFoisLaMemeCommandeNeRetireQuUneFois() {
        stock("p1", 5);
        service.reserver(commande("c1", article("p1", 2)));
        service.reserver(commande("c1", article("p1", 2)));   // a retry
        assertThat(quantite("p1")).isEqualTo(3);
    }

    @Test
    void libererRendLeStockUneSeuleFois() {
        stock("p1", 5);
        service.reserver(commande("c1", article("p1", 2)));
        service.liberer("c1");
        service.liberer("c1");   // a retry
        assertThat(quantite("p1")).isEqualTo(5);
    }

    @Test
    void libererUneCommandeInconnueNeFaitRien() {
        stock("p1", 5);
        service.liberer("jamais-vue");
        assertThat(quantite("p1")).isEqualTo(5);
    }

    // ---------- HTTP contract used by Commande ----------

    @Test
    void stockInsuffisantRepond409AvecLesProduits() throws Exception {
        stock("p1", 0);
        HttpResponse<String> response = post("/api/catalogue/reservations",
                "{\"numCommande\":\"c1\",\"articles\":[{\"skuCode\":\"p1\",\"quantite\":1}]}");
        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(response.body()).contains("\"skuCodes\":[\"p1\"]");
    }

    @Test
    void reservationValideRepond200() throws Exception {
        stock("p1", 3);
        HttpResponse<String> response = post("/api/catalogue/reservations",
                "{\"numCommande\":\"c1\",\"articles\":[{\"skuCode\":\"p1\",\"quantite\":1}]}");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(quantite("p1")).isEqualTo(2);
    }

    @Test
    void quantiteNulleOuListeVideRepond400() throws Exception {
        assertThat(post("/api/catalogue/reservations",
                "{\"numCommande\":\"c1\",\"articles\":[{\"skuCode\":\"p1\",\"quantite\":0}]}").statusCode())
                .isEqualTo(400);
        assertThat(post("/api/catalogue/reservations",
                "{\"numCommande\":\"c1\",\"articles\":[]}").statusCode())
                .isEqualTo(400);
    }

    @Test
    void produitInconnuApparaitCommeEpuise() {
        assertThat(service.etatDuStock(List.of("inconnu")))
                .singleElement()
                .satisfies(r -> {
                    assertThat(r.quantite()).isZero();
                    assertThat(r.estEnStock()).isFalse();
                });
    }
}
