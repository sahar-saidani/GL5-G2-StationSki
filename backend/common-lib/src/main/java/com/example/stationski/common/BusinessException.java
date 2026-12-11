package com.example.stationski.common;

import org.springframework.http.HttpStatus;

/** Erreur métier portant le statut HTTP à renvoyer au client. */
public class BusinessException extends RuntimeException {
    private final HttpStatus status;

    public BusinessException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public static BusinessException missing(String resource) {
        return new BusinessException(HttpStatus.NOT_FOUND, resource + " introuvable");
    }

    public static BusinessException conflict(String message) {
        return new BusinessException(HttpStatus.CONFLICT, message);
    }

    public static BusinessException unavailable(String message) {
        return new BusinessException(HttpStatus.SERVICE_UNAVAILABLE, message);
    }
}
