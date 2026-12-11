package com.example.stationski.payment.config;

import java.time.Duration;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

/**
 * TP4 : RestTemplate @LoadBalanced. Ribbon est retiré de Spring Cloud 2022 : c'est Spring Cloud LoadBalancer
 * (même annotation) qui répartit les appels entre les instances enregistrées dans Eureka.
 */
@Configuration
public class RestTemplateConfig {

    @Bean
    @LoadBalanced
    public RestTemplate restTemplate(RestTemplateBuilder builder) {
        return builder
                .setConnectTimeout(Duration.ofSeconds(2))   // erreur réseau / service injoignable
                .setReadTimeout(Duration.ofSeconds(5))      // défaillance de temps de réponse (> 5 s)
                .build();
    }
}
