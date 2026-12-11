package com.example.stationski.payment.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.axonframework.serialization.Serializer;
import org.axonframework.serialization.json.JacksonSerializer;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

/** Sérialise commandes, événements et requêtes en JSON avec l'ObjectMapper de Spring (dates ISO, BigDecimal). */
@Configuration
public class AxonSerializationConfig {

    private Serializer json(ObjectMapper mapper) {
        return JacksonSerializer.builder().objectMapper(mapper.copy()).lenientDeserialization().build();
    }

    @Bean
    @Primary
    public Serializer generalSerializer(ObjectMapper mapper) {
        return json(mapper);
    }

    @Bean
    @Qualifier("eventSerializer")
    public Serializer eventSerializer(ObjectMapper mapper) {
        return json(mapper);
    }

    @Bean
    @Qualifier("messageSerializer")
    public Serializer messageSerializer(ObjectMapper mapper) {
        return json(mapper);
    }
}
