package com.example.stationski.payment.controllers;

import com.example.stationski.common.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.queryhandling.QueryExecutionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Un refus levé dans l'agrégat (ex. remboursement concurrent) revient encapsulé par Axon : on le traduit en 409.
 * Les cas courants sont déjà filtrés en amont par {@code PaymentRules} dans le service.
 */
@RestControllerAdvice
public class AxonExceptionAdvice {

    @ExceptionHandler({CommandExecutionException.class, QueryExecutionException.class})
    public ResponseEntity<ErrorResponse> axon(RuntimeException ex, HttpServletRequest request) {
        HttpStatus status = ex instanceof CommandExecutionException ? HttpStatus.CONFLICT
                : HttpStatus.INTERNAL_SERVER_ERROR;
        return ResponseEntity.status(status).body(new ErrorResponse(
                LocalDateTime.now(ZoneId.systemDefault()), status.value(), ex.getMessage(), request.getRequestURI()));
    }
}
