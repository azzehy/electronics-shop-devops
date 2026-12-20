package ms.ensaj.auth;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mysql.MySQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Starts the real Auth service against a real MySQL (in Docker, via Testcontainers)
 * and calls its HTTP API like the frontend would.
 */
@SpringBootTest(properties = "management.endpoint.health.probes.enabled=true")   // as on Kubernetes
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Testcontainers
class AuthApiIntegrationTest {

    /** Throwaway MySQL. @ServiceConnection gives its URL/user/password to Spring automatically. */
    @Container
    @ServiceConnection
    static MySQLContainer mysql = new MySQLContainer("mysql:8.4");

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper json;

    private String uniqueEmail() {
        return "user-" + UUID.randomUUID() + "@test.local";
    }

    private MvcResult register(String email, String password) throws Exception {
        String body = """
                {"nom":"Test User","email":"%s","password":"%s"}""".formatted(email, password);
        return mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn();
    }

    private MvcResult login(String email, String password) throws Exception {
        String body = """
                {"email":"%s","password":"%s"}""".formatted(email, password);
        return mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn();
    }

    private String tokenOf(MvcResult result) throws Exception {
        JsonNode node = json.readTree(result.getResponse().getContentAsString());
        return node.get("token").asString();
    }

    @Test
    void registerReturnsATokenAndANormalUser() throws Exception {
        MvcResult result = register(uniqueEmail(), "secret123");

        assertThat(result.getResponse().getStatus()).isEqualTo(201);
        JsonNode body = json.readTree(result.getResponse().getContentAsString());
        assertThat(body.get("token").asString()).isNotBlank();
        assertThat(body.at("/user/role").asString()).isEqualTo("USER");
    }

    @Test
    void registeringTheSameEmailTwiceIsRejected() throws Exception {
        String email = uniqueEmail();
        register(email, "secret123");

        assertThat(register(email, "secret123").getResponse().getStatus()).isEqualTo(409);
    }

    @Test
    void registerValidatesTheInput() throws Exception {
        assertThat(register("not-an-email", "secret123").getResponse().getStatus()).isEqualTo(400);
        assertThat(register(uniqueEmail(), "123").getResponse().getStatus()).isEqualTo(400);
    }

    @Test
    void loginWorksOnlyWithTheRightPassword() throws Exception {
        String email = uniqueEmail();
        register(email, "secret123");

        assertThat(login(email, "secret123").getResponse().getStatus()).isEqualTo(200);
        assertThat(login(email, "wrong-password").getResponse().getStatus()).isEqualTo(401);
        assertThat(login("nobody@test.local", "secret123").getResponse().getStatus()).isEqualTo(401);
    }

    @Test
    void meNeedsAValidToken() throws Exception {
        String email = uniqueEmail();
        String token = tokenOf(register(email, "secret123"));

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));

        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer not.a.real.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void theDefaultAdminIsCreatedAtStartup() throws Exception {
        // values come from src/test/resources/application-test.properties
        MvcResult result = login("admin@test.local", "Admin-Test-Pass-1");

        assertThat(result.getResponse().getStatus()).isEqualTo(200);
        assertThat(json.readTree(result.getResponse().getContentAsString()).at("/user/role").asString())
                .isEqualTo("ADMIN");
    }

    // Regression test: the probes got a 401, so Kubernetes considered a healthy service as never started
    @Test
    void kubernetesProbesArePublicButOtherActuatorEndpointsAreNot() throws Exception {
        mvc.perform(get("/actuator/health/liveness")).andExpect(status().isOk());
        mvc.perform(get("/actuator/health/readiness")).andExpect(status().isOk());
        mvc.perform(get("/actuator/env")).andExpect(status().isUnauthorized());
    }

    // Found in the cluster: Prometheus got a 401 from this service (the only backend with its own security)
    @Test
    void prometheusCanScrapeTheMetricsWithoutAToken() throws Exception {
        mvc.perform(get("/actuator/prometheus"))
                .andExpect(status().isOk())
                .andExpect(result -> assertThat(result.getResponse().getContentAsString()).contains("jvm_memory_used_bytes"));
    }

    @Test
    void registerCannotCreateAnAdmin() throws Exception {
        String body = """
                {"nom":"Hacker","email":"%s","password":"secret123","role":"ADMIN"}""".formatted(uniqueEmail());
        MvcResult result = mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(body))
                .andReturn();

        assertThat(json.readTree(result.getResponse().getContentAsString()).at("/user/role").asString())
                .isEqualTo("USER");
    }
}
