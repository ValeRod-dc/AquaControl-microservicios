package cl.duoc.alertas.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    @Bean
    @LoadBalanced
    RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }

    @Bean
    RestClient medicionesRestClient(
            @Qualifier("loadBalancedRestClientBuilder") RestClient.Builder builder) {
        return builder.clone().baseUrl("http://mediciones").build();
    }

    @Bean
    RestClient granjasPuntosRestClient(
            @Qualifier("loadBalancedRestClientBuilder") RestClient.Builder builder) {
        return builder.clone().baseUrl("http://granjas-puntos").build();
    }
}
