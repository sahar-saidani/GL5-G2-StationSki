package com.example.stationski.payment.cqrs.command;

import com.example.stationski.payment.entities.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChangePaymentStatusCommand {
    @TargetAggregateIdentifier
    private String paymentId;
    private PaymentStatus status;
}
