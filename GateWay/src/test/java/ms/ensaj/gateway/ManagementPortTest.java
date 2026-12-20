package ms.ensaj.gateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prometheus scrapes the gateway on a separate management port, which only exists on the pod
 * network (no Service, no Ingress, not published by Docker Compose).
 * The public port must keep protecting the metrics; the management port must serve them
 * without a token, because Prometheus has none.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "management.server.port=0")
@ActiveProfiles("test")
class ManagementPortTest {

    @Value("${local.server.port}")
    int port;

    @Value("${local.management.port}")
    int managementPort;

    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> get(int onPort, String path) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + onPort + path)).build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void metricsAreServedOnTheManagementPortWithoutAToken() throws Exception {
        get(port, "/PRODUIT/api/produit");   // one request through the gateway, so there is something to count

        HttpResponse<String> res = get(managementPort, "/actuator/prometheus");
        assertThat(res.statusCode()).isEqualTo(200);
        assertThat(res.body())
                .contains("jvm_memory_used_bytes")
                // histogram buckets (percentiles-histogram=true): what p95 latency is computed from
                .contains("http_server_requests_seconds_bucket");
    }

    @Test
    void probesAnswerOnTheManagementPort() throws Exception {
        assertThat(get(managementPort, "/actuator/health/liveness").statusCode()).isEqualTo(200);
        assertThat(get(managementPort, "/actuator/health/readiness").statusCode()).isEqualTo(200);
    }

    @Test
    void thePublicPortNoLongerServesActuatorAtAll() throws Exception {
        // Not 200, whatever the reason (401 from security or 404 because actuator moved away)
        assertThat(get(port, "/actuator/prometheus").statusCode()).isNotEqualTo(200);
        assertThat(get(port, "/actuator/env").statusCode()).isNotEqualTo(200);
    }
}
