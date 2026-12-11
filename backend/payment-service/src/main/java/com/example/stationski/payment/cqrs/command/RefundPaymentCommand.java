package com.example.stationski.payment.cqrs.command;

import java.math.BigDecimal;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RefundPaymentCommand {
    @TargetAggregateIdentifier
    private String paymentId;
    private BigDecimal amount;
    private String reason;
}
