package ms.ensaj.commande.config;

import io.netty.channel.ChannelOption;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import reactor.netty.http.client.HttpClient;
import reactor.util.retry.Retry;

import java.net.ConnectException;
import java.net.NoRouteToHostException;

@Configuration
public class WebClientConfig {

    private static final int CONNECT_TIMEOUT_MS = 500;

    /**
     * During a rolling update Eureka may still list a pod that is gone. Give up on it quickly and try again:
     * this filter is added before the load balancer's, so every attempt picks an instance again.
     * Only when the connection could not be OPENED: nothing was sent, so repeating is always safe.
     * A slow or failing service is not retried (that would add load to a service in trouble).
     */
    @Bean
    @LoadBalanced
    public WebClient.Builder webClientBuilder() {
        HttpClient http = HttpClient.create().option(ChannelOption.CONNECT_TIMEOUT_MILLIS, CONNECT_TIMEOUT_MS);
        return WebClient.builder()
                .clientConnector(new ReactorClientHttpConnector(http))
                .filter((request, next) -> next.exchange(request)
                        .retryWhen(Retry.max(2)
                                .filter(WebClientConfig::connexionImpossible)
                                .onRetryExhaustedThrow((spec, signal) -> signal.failure())));
    }

    static boolean connexionImpossible(Throwable e) {
        return e instanceof WebClientRequestException
                && (e.getCause() instanceof ConnectException || e.getCause() instanceof NoRouteToHostException);
    }
}
