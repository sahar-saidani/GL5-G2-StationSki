package com.example.stationski.common;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Permet d'observer l'équilibrage de charge (TP4) : GET /{nom-du-service}/instance
 * renvoie le port de l'instance qui a répondu.
 */
@RestController
public class InstanceController {
    private final Environment environment;
    private final String applicationName;

    public InstanceController(Environment environment,
                              @Value("${spring.application.name:unknown}") String applicationName) {
        this.environment = environment;
        this.applicationName = applicationName;
    }

    @GetMapping("/${spring.application.name:unknown}/instance")
    public Map<String, Object> instance() {
        Map<String, Object> info = new LinkedHashMap<>();
        info.put("service", applicationName);
        info.put("port", environment.getProperty("local.server.port"));
        info.put("instanceId", environment.getProperty("eureka.instance.instance-id", "n/a"));
        return info;
    }
}
