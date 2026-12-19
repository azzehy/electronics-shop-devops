package ms.ensaj.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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

import javax.crypto.spec.SecretKeySpec;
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

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        // Rules are checked from top to bottom: the first one that matches wins.
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .authorizeExchange(exchange -> exchange
                        .pathMatchers(HttpMethod.OPTIONS, "/**").permitAll()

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

                        // health/info are public (Docker, Kubernetes, monitoring);
                        // other actuator endpoints (env, heapdump...) can leak secrets: admin only
                        .pathMatchers("/actuator/health/**", "/actuator/info").permitAll()
                        .pathMatchers("/actuator/**").hasRole("ADMIN")

                        // everything else (orders, clients, ...) needs a logged-in user
                        .anyExchange().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(rolesConverter())))
                .build();
    }
}
