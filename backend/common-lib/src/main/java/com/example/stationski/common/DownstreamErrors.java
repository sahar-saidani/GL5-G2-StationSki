package com.example.stationski.common;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;

/**
 * Traduit une réponse d'erreur d'un microservice appelé.
 * <ul>
 *   <li>4xx : refus métier définitif -> {@link BusinessException} (jamais rejoué, ignoré par Retry/CircuitBreaker) ;</li>
 *   <li>5xx / réseau : l'exception d'origine est conservée pour que Resilience4j rejoue puis ouvre le circuit.</li>
 * </ul>
 */
public final class DownstreamErrors {
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private DownstreamErrors() { }

    public static RuntimeException translate(int status, String body, RuntimeException original) {
        if (status >= 400 && status < 500) {
            HttpStatus http = HttpStatus.resolve(status);
            return new BusinessException(http == null ? HttpStatus.BAD_REQUEST : http, extractMessage(body, status));
        }
        return original;
    }

    /** Fallback commun : conserve les erreurs métier, sinon répond 503. */
    public static BusinessException unavailable(String service, Throwable cause) {
        if (cause instanceof BusinessException) {
            return (BusinessException) cause;
        }
        return BusinessException.unavailable("Service '" + service + "' indisponible, réessayer plus tard");
    }

    static String extractMessage(String body, int status) {
        if (body != null && !body.trim().isEmpty()) {
            try {
                JsonNode node = MAPPER.readTree(body);
                if (node != null && node.hasNonNull("message")) {
                    return node.get("message").asText();
                }
            } catch (Exception ignored) {
                // corps non JSON : message générique ci-dessous
            }
        }
        return "Requête refusée par le service distant (HTTP " + status + ")";
    }
}
