package ms.ensaj.gateway;


import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RequestPredicates;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.ServerResponse;

@Configuration
public class Routes {

    /*@Bean
    public RouterFunction<ServerResponse> serviceProduitRoute() {
        return route("service-produit")
                .route(RequestPredicates.path("/api/produit/**"),
                        HandlerFunctions.http("http://localhost:8083"))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> serviceCatalogueRoute() {
        return route("service-catalogue")
                .route(RequestPredicates.path("/api/catalogue/**"),
                        HandlerFunctions.http("http://localhost:8082"))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> serviceCommandeRoute() {
        return route("service-commande")
                .route(RequestPredicates.path("/api/commande/**"),
                        HandlerFunctions.http("http://localhost:8081"))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> eurekaRoute() {
        return route("eureka")
                .route(RequestPredicates.path("/eureka/**"),
                        HandlerFunctions.http("http://localhost:8761"))
                .build();
    }*/
}