package ms.ensaj.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverterAdapter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.util.matcher.AndServerWebExchangeMatcher;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatcher;
import org.springframework.security.web.server.util.matcher.ServerWebExchangeMatchers;

import javax.crypto.spec.SecretKeySpec;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    /**
     * Validates the JWTs issued by the Auth service.
     * jwt.secret must be identical to the one in Auth/application.properties.
     */
    @Bean
    public ReactiveJwtDecoder jwtDecoder(@Value("${jwt.secret}") String secret) {
        SecretKeySpec key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
        return NimbusReactiveJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    }

    /**
     * Our tokens carry the role in a "roles" claim, e.g. "roles": ["ADMIN"].
     * Spring expects authorities like "ROLE_ADMIN", so we read that claim and add the prefix.
     */
    private ReactiveJwtAuthenticationConverterAdapter rolesConverter() {
        JwtGrantedAuthoritiesConverter authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("roles");
        authorities.setAuthorityPrefix("ROLE_");

        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(authorities);
        return new ReactiveJwtAuthenticationConverterAdapter(converter);
    }

    /**
     * Matches requests that arrived on the management port (management.server.port), which in
     * Kubernetes only exists on the pod network: no Service or Ingress points at it.
     * Spring Boot publishes the real ports as "local.server.port" / "local.management.port" once the
     * servers have started. Without a separate management port (Docker Compose, IntelliJ) the
     * management port is reported as the SAME number as the server port: that case must never match,
     * or the public port would serve metrics without a token (a test caught exactly that).
     */
    private static ServerWebExchangeMatcher onManagementPort(Environment env) {
        return exchange -> {
            Integer managementPort = env.getProperty("local.management.port", Integer.class);
            Integer serverPort = env.getProperty("local.server.port", Integer.class);
            InetSocketAddress local = exchange.getRequest().getLocalAddress();
            boolean match = managementPort != null && !managementPort.equals(serverPort)
                    && local != null && local.getPort() == managementPort;
            return match ? ServerWebExchangeMatcher.MatchResult.match() : ServerWebExchangeMatcher.MatchResult.notMatch();
        };
    }

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http, Environment env) {
        // Rules are checked from top to bottom: the first one that matches wins.
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // the backend services' actuators (metrics, env, ...) are internal: never
                        // reachable through the gateway, whoever asks. Prometheus scrapes the pods directly.
                        .pathMatchers("/*/actuator/**").denyAll()

                        // login / register are public
                        .pathMatchers(HttpMethod.POST,
                                "/AUTH-SERVICE/api/auth/login",
                                "/AUTH-SERVICE/api/auth/register").permitAll()

                        // anyone can browse the products...
                        .pathMatchers(HttpMethod.GET, "/PRODUIT/api/produit/**").permitAll()
                        // ...but only an admin can create, edit or delete them
                        .pathMatchers(HttpMethod.POST, "/PRODUIT/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/PRODUIT/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/PRODUIT/**").hasRole("ADMIN")

                        // stock: reservations are internal (Commande calls Catalogue directly, never
                        // through here): nobody may reserve or release stock from outside, not even an admin
                        .pathMatchers("/SERVICE-CATALOGUE/api/catalogue/reservations/**").denyAll()
                        // anyone can see what is in stock; only an admin can change it
                        .pathMatchers(HttpMethod.GET, "/SERVICE-CATALOGUE/api/catalogue").permitAll()
                        .pathMatchers("/SERVICE-CATALOGUE/**").hasRole("ADMIN")

                        // metrics: open to Prometheus (which has no token), but ONLY on the internal
                        // management port. On the public port they stay admin-only (rule below).
                        .matchers(new AndServerWebExchangeMatcher(
                                onManagementPort(env),
                                ServerWebExchangeMatchers.pathMatchers(HttpMethod.GET, "/actuator/prometheus"))).permitAll()

                        // health/info are public (Docker, Kubernetes, monitoring);
                        // other actuator endpoints (env, heapdump...) can leak secrets: admin only
                        .pathMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        .pathMatchers("/actuator/**").hasRole("ADMIN")

                        // everything else (orders, ...) needs a logged-in user
                        .anyExchange().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(rolesConverter())))
                .build();
    }
}
