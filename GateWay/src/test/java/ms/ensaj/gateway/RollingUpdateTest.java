package ms.ensaj.gateway;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A rolling update seen from the gateway: the registry lists two instances, but one is already gone.
 * No user may notice, and no request may be executed twice.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient(timeout = "20s")
@ActiveProfiles("test")
class RollingUpdateTest {

    static final HttpServer alive;
    static final List<String> received = new CopyOnWriteArrayList<>();
    static volatile int answer;

    static {
        try {
            alive = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        alive.createContext("/", exchange -> {
            received.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(answer, -1);
            exchange.close();
        });
        alive.start();
    }

    @DynamicPropertySource
    static void registry(DynamicPropertyRegistry registry) {
        String instances = "spring.cloud.discovery.client.simple.instances[AUTH-SERVICE]";
        registry.add(instances + "[0].uri", () -> "http://localhost:1");   // gone: nothing listens there
        registry.add(instances + "[1].uri", () -> "http://localhost:" + alive.getAddress().getPort());
    }

    @Autowired
    WebTestClient client;

    @BeforeEach
    void reset() {
        received.clear();
    }

    @AfterAll
    static void stop() {
        alive.stop(0);
    }

    private int post(String body) {
        return client.post().uri("/AUTH-SERVICE/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body).exchange().returnResult(Void.class).getStatus().value();
    }

    @Test
    void requestsMoveOnToTheInstanceThatAnswers() {
        answer = 200;
        for (int i = 1; i <= 6; i++) {
            assertThat(post("{\"n\":" + i + "}")).isEqualTo(200);
        }
        // each one arrived exactly once, with its body
        assertThat(received).containsExactly("{\"n\":1}", "{\"n\":2}", "{\"n\":3}", "{\"n\":4}", "{\"n\":5}", "{\"n\":6}");
    }

    @Test
    void anErrorAnswerIsNeverRetried() {
        answer = 500;
        assertThat(post("{}")).isEqualTo(500);
        assertThat(received).hasSize(1);
    }
}
