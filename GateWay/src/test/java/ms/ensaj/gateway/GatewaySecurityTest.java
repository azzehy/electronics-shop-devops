package ms.ensaj.gateway;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;

import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Checks the Gateway security rules: who may call what.
 * No backend service runs here, so a request that PASSES security ends with 404 (no route),
 * while a blocked request ends with 401 (no/invalid token) or 403 (wrong role).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@ActiveProfiles("test")
class GatewaySecurityTest {

    @Autowired
    WebTestClient client;

    @Value("${jwt.secret}")
    String secret;

    @Value("${local.server.port}")
    int port;

    /** Builds a token exactly like the Auth service does, signed with the same secret. */
    private String token(String role, String signingSecret, Instant expiresAt) {
        SecretKeySpec key = new SecretKeySpec(signingSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("electronics-shop-auth")
                .subject("42")
                .issuedAt(expiresAt.minusSeconds(3600))
                .expiresAt(expiresAt)
                .claim("roles", List.of(role))
                .build();
        return new NimbusJwtEncoder(new ImmutableSecret<>(key))
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    private String userToken() {
        return token("USER", secret, Instant.now().plusSeconds(3600));
    }

    private String adminToken() {
        return token("ADMIN", secret, Instant.now().plusSeconds(3600));
    }

    private int status(WebTestClient.RequestHeadersSpec<?> request) {
        return request.exchange().returnResult(Void.class).getStatus().value();
    }

    // ---------- public endpoints ----------

    @Test
    void browsingProductsNeedsNoToken() {
        // 404 = security let it through (there is just no backend in this test)
        assertThat(status(client.get().uri("/PRODUIT/api/produit"))).isEqualTo(404);
    }

    @Test
    void loginAndRegisterAreOpen() {
        assertThat(status(client.post().uri("/AUTH-SERVICE/api/auth/login"))).isEqualTo(404);
        assertThat(status(client.post().uri("/AUTH-SERVICE/api/auth/register"))).isEqualTo(404);
    }

    @Test
    void healthIsPublic() {
        assertThat(status(client.get().uri("/actuator/health"))).isEqualTo(200);
    }

    /** A backend service's actuator is never reachable through the gateway, not even by an admin. */
    @Test
    void backendActuatorsAreNeverReachableThroughTheGateway() {
        assertThat(status(client.get().uri("/AUTH-SERVICE/actuator/prometheus"))).isEqualTo(401);
        assertThat(status(client.get().uri("/SERVICE-COMMANDE/actuator/env").header("Authorization", "Bearer " + userToken()))).isEqualTo(403);
        assertThat(status(client.get().uri("/PRODUIT/actuator/prometheus").header("Authorization", "Bearer " + adminToken()))).isEqualTo(403);
    }

    /** No separate management port here (like Docker Compose): metrics stay admin-only. */
    @Test
    void metricsOnThePublicPortAreAdminOnly() {
        assertThat(status(client.get().uri("/actuator/prometheus"))).isEqualTo(401);
        assertThat(status(client.get().uri("/actuator/prometheus").header("Authorization", "Bearer " + userToken()))).isEqualTo(403);
        assertThat(status(client.get().uri("/actuator/prometheus").header("Authorization", "Bearer " + adminToken()))).isEqualTo(200);
    }

    // ---------- admin-only product management ----------

    @Test
    void creatingAProductWithoutTokenIs401() {
        assertThat(status(client.post().uri("/PRODUIT/api/produit"))).isEqualTo(401);
    }

    @Test
    void normalUserCannotChangeProducts() {
        String user = "Bearer " + userToken();
        assertThat(status(client.post().uri("/PRODUIT/api/produit").header("Authorization", user))).isEqualTo(403);
        assertThat(status(client.put().uri("/PRODUIT/api/produit/1").header("Authorization", user))).isEqualTo(403);
        assertThat(status(client.delete().uri("/PRODUIT/api/produit/1").header("Authorization", user))).isEqualTo(403);
    }

    @Test
    void adminCanChangeProducts() {
        String admin = "Bearer " + adminToken();
        assertThat(status(client.post().uri("/PRODUIT/api/produit").header("Authorization", admin))).isEqualTo(404);
        assertThat(status(client.delete().uri("/PRODUIT/api/produit/1").header("Authorization", admin))).isEqualTo(404);
    }

    // ---------- bad tokens ----------

    @Test
    void tokenSignedWithAnotherSecretIsRejected() {
        String forged = token("ADMIN", "an-attacker-secret-that-is-also-32-chars-long!!", Instant.now().plusSeconds(3600));
        assertThat(status(client.post().uri("/PRODUIT/api/produit").header("Authorization", "Bearer " + forged)))
                .isEqualTo(401);
    }

    @Test
    void expiredTokenIsRejected() {
        String expired = token("ADMIN", secret, Instant.now().minusSeconds(3600));
        assertThat(status(client.post().uri("/PRODUIT/api/produit").header("Authorization", "Bearer " + expired)))
                .isEqualTo(401);
    }

    // ---------- other protected routes ----------

    @Test
    void ordersNeedALoggedInUser() {
        assertThat(status(client.post().uri("/SERVICE-COMMANDE/api/commande"))).isEqualTo(401);
        assertThat(status(client.post().uri("/SERVICE-COMMANDE/api/commande")
                .header("Authorization", "Bearer " + userToken()))).isEqualTo(404);
    }

    // ---------- stock (Catalogue) ----------

    @Test
    void readingStockNeedsNoToken() {
        assertThat(status(client.get().uri("/SERVICE-CATALOGUE/api/catalogue?skuCode=p1"))).isEqualTo(404);
    }

    @Test
    void settingStockIsAdminOnly() {
        assertThat(status(client.put().uri("/SERVICE-CATALOGUE/api/catalogue/p1/stock"))).isEqualTo(401);
        assertThat(status(client.put().uri("/SERVICE-CATALOGUE/api/catalogue/p1/stock")
                .header("Authorization", "Bearer " + userToken()))).isEqualTo(403);
        assertThat(status(client.put().uri("/SERVICE-CATALOGUE/api/catalogue/p1/stock")
                .header("Authorization", "Bearer " + adminToken()))).isEqualTo(404);
    }

    @Test
    void reservingOrReleasingStockIsBlockedForEveryone() {
        // only Commande may do this, from inside the network: even an admin is refused here
        for (String path : List.of("/SERVICE-CATALOGUE/api/catalogue/reservations",
                "/SERVICE-CATALOGUE/api/catalogue/reservations/c1/liberation")) {
            assertThat(status(client.post().uri(path).header("Authorization", "Bearer " + userToken())))
                    .isEqualTo(403);
            assertThat(status(client.post().uri(path).header("Authorization", "Bearer " + adminToken())))
                    .isEqualTo(403);
        }
    }

    @Test
    void pathTricksCannotReachReservations() {
        // trailing slash, double slash, encoded slash: all must stay blocked
        String admin = "Bearer " + adminToken();
        assertThat(status(client.post().uri("/SERVICE-CATALOGUE/api/catalogue/reservations/").header("Authorization", admin)))
                .isIn(400, 403);
        assertThat(status(client.post().uri("/SERVICE-CATALOGUE/api//catalogue/reservations").header("Authorization", admin)))
                .isIn(400, 403);
        assertThat(status(client.post().uri(URI.create("http://localhost:" + port + "/SERVICE-CATALOGUE/api/catalogue%2Freservations")).header("Authorization", admin)))
                .isIn(400, 403);
    }

    @Test
    void sensitiveActuatorEndpointsAreAdminOnly() {
        assertThat(status(client.get().uri("/actuator/env"))).isEqualTo(401);
        assertThat(status(client.get().uri("/actuator/env").header("Authorization", "Bearer " + userToken())))
                .isEqualTo(403);
        assertThat(status(client.get().uri("/actuator/env").header("Authorization", "Bearer " + adminToken())))
                .isEqualTo(200);
    }
}
