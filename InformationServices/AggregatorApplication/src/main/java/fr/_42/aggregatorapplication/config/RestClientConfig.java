package fr._42.aggregatorapplication.config;

import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class RestClientConfig {

    /*
     * A load-balanced RestClient resolves the host part of a URI
     * (e.g. http://COUNTRIESAPPLICATION) through Eureka instead of DNS,
     * so no hostname or port ever appears in the code.
     */
    @Bean
    @LoadBalanced
    public RestClient.Builder loadBalancedRestClientBuilder() {
        return RestClient.builder();
    }
}
