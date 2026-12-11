package com.example.stationski.payment.services;

import com.example.stationski.common.BusinessException;
import com.example.stationski.common.Checks;
import com.example.stationski.payment.clients.SkierGateway;
import com.example.stationski.payment.cqrs.aggregate.PaymentRules;
import com.example.stationski.payment.cqrs.command.ChangePaymentStatusCommand;
import com.example.stationski.payment.cqrs.command.RecordPaymentCommand;
import com.example.stationski.payment.cqrs.command.RefundPaymentCommand;
import com.example.stationski.payment.cqrs.query.Queries;
import com.example.stationski.payment.cqrs.query.QueryResults;
import com.example.stationski.payment.dto.PaymentReceipt;
import com.example.stationski.payment.dto.PaymentResponse;
import com.example.stationski.payment.dto.Requests;
import com.example.stationski.payment.dto.SkierSnapshot;
import com.example.stationski.payment.entities.PaymentMethod;
import com.example.stationski.payment.entities.PaymentView;
import com.example.stationski.payment.entities.RefundView;
import com.example.stationski.payment.repositories.PaymentViewRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * Façade applicative CQRS : les écritures passent par le CommandGateway (agrégat -> événements),
 * les lectures par le QueryGateway (projection MySQL). La projection étant asynchrone (tracking processor),
 * une écriture attend brièvement que son effet soit visible avant de répondre ("read your writes").
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final String PAYMENT = "Paiement";
    private static final long AWAIT_TIMEOUT_MS = 5000;
    private static final long AWAIT_STEP_MS = 40;

    private final CommandGateway commandGateway;
    private final QueryGateway queryGateway;
    private final SkierGateway skierGateway;
    private final PaymentViewRepository paymentRepository;

    // ================================================================== COMMANDES

    public PaymentResponse recordPayment(Requests.PaymentInput input) {
        Checks.id(input.getSkierId());
        Checks.id(input.getSubscriptionId());
        Checks.money(input.getAmount());
        Checks.require(input.getAmount().signum() > 0 && input.getMethod() != null,
                "Montant strictement positif et moyen de paiement requis");
        SkierSnapshot skier = skierGateway.getSkier(input.getSkierId());
        SkierSnapshot.SubscriptionSnapshot sub = skierGateway.getSubscription(input.getSubscriptionId());
        if (skier.getSubscription() == null || !sub.getNumSub().equals(skier.getSubscription().getNumSub())) {
            throw BusinessException.conflict("Abonnement non affecté à ce skieur");
        }
        String reference = input.getTransactionReference();
        if (reference != null) {
            Checks.text(reference, "Référence de transaction");
            if (paymentRepository.existsByTransactionReference(reference)) {
                throw BusinessException.conflict("Référence de transaction déjà enregistrée");
            }
        }
        String paymentId = UUID.randomUUID().toString();
        commandGateway.sendAndWait(new RecordPaymentCommand(paymentId, skier.getNumSkier(), skier.getFirstName(),
                skier.getLastName(), sub.getNumSub(), sub.getTypeSub(), sub.getPrice(), sub.getStartDate(),
                sub.getEndDate(), input.getAmount(), input.getMethod(), reference, "SKI-" + UUID.randomUUID(),
                LocalDateTime.now(ZoneId.systemDefault())));
        PaymentView view = awaitView(paymentId);
        log.info("Paiement enregistré : id={}, montant={}", view.getId(), view.getAmount());
        return new PaymentResponse(view);
    }

    public PaymentResponse changeStatus(Long id, Requests.PaymentState input) {
        Checks.require(input.getStatus() != null, "Statut requis");
        PaymentView current = findView(id);
        if (!PaymentRules.checkTransition(current.getStatus(), input.getStatus())) {
            return new PaymentResponse(current);
        }
        commandGateway.sendAndWait(new ChangePaymentStatusCommand(current.getAggregateId(), input.getStatus()));
        waitUntil(() -> findViewOrNull(id) != null && findViewOrNull(id).getStatus() == input.getStatus());
        return new PaymentResponse(findView(id));
    }

    public RefundView refund(Long id, Requests.RefundInput input) {
        Checks.money(input.getAmount());
        Checks.require(input.getAmount().signum() > 0, "Remboursement strictement positif requis");
        Checks.text(input.getReason(), "Motif");
        PaymentView current = findView(id);
        PaymentRules.checkRefund(current.getStatus(), current.getAmount(), current.getRefundedAmount(),
                input.getAmount());
        int before = refundsOf(id).size();
        commandGateway.sendAndWait(new RefundPaymentCommand(current.getAggregateId(), input.getAmount(),
                input.getReason()));
        waitUntil(() -> refundsOf(id).size() > before);
        List<RefundView> refunds = refundsOf(id);
        if (refunds.size() <= before) {
            throw new BusinessException(HttpStatus.ACCEPTED, "Remboursement accepté, projection en cours");
        }
        return refunds.get(refunds.size() - 1);
    }

    // ================================================================== REQUÊTES

    public PaymentResponse get(Long id) {
        return new PaymentResponse(findView(id));
    }

    public List<PaymentResponse> bySkier(Long skierId) {
        Checks.id(skierId);
        skierGateway.getSkier(skierId);   // 404 si le skieur n'existe pas
        return toResponses(queryGateway.query(new Queries.GetPaymentsBySkierQuery(skierId),
                ResponseTypes.instanceOf(QueryResults.PaymentList.class)).join().getPayments());
    }

    public List<PaymentResponse> bySubscription(Long subscriptionId) {
        Checks.id(subscriptionId);
        skierGateway.getSubscription(subscriptionId);   // 404 si l'abonnement n'existe pas
        return toResponses(queryGateway.query(new Queries.GetPaymentsBySubscriptionQuery(subscriptionId),
                ResponseTypes.instanceOf(QueryResults.PaymentList.class)).join().getPayments());
    }

    public List<RefundView> refunds(Long paymentId) {
        findView(paymentId);
        return refundsOf(paymentId);
    }

    public PaymentReceipt receipt(Long id) {
        PaymentView p = findView(id);
        BigDecimal net = p.getPaidAt() == null ? BigDecimal.ZERO : p.getAmount().subtract(p.getRefundedAmount());
        return new PaymentReceipt(p.getReceiptNumber(), p.getId(), p.getSkierId(),
                p.getSkierFirstName() + " " + p.getSkierLastName(), p.getSubscriptionId(), p.getPaymentDate(),
                p.getPaidAt(), p.getMethod(), p.getStatus(), p.getAmount(), p.getRefundedAmount(), net,
                refundsOf(id));
    }

    /** Montant net encaissé, par moyen de paiement (ou tous si method == null). */
    public BigDecimal collectedAmount(PaymentMethod method) {
        return queryGateway.query(new Queries.GetCollectedAmountQuery(method),
                ResponseTypes.instanceOf(BigDecimal.class)).join();
    }

    public boolean skierHasPayments(Long skierId) {
        return paymentRepository.existsBySkierId(skierId);
    }

    public boolean subscriptionHasPayments(Long subscriptionId) {
        return paymentRepository.existsBySubscriptionId(subscriptionId);
    }

    // ================================================================== utilitaires

    private PaymentView findView(Long id) {
        Checks.id(id);
        PaymentView view = findViewOrNull(id);
        if (view == null) {
            throw BusinessException.missing(PAYMENT);
        }
        return view;
    }

    private PaymentView findViewOrNull(Long id) {
        Optional<PaymentView> found = queryGateway.query(new Queries.GetPaymentByIdQuery(id),
                ResponseTypes.optionalInstanceOf(PaymentView.class)).join();
        return found.orElse(null);
    }

    private List<RefundView> refundsOf(Long paymentId) {
        return queryGateway.query(new Queries.GetRefundsQuery(paymentId),
                ResponseTypes.instanceOf(QueryResults.RefundList.class)).join().getRefunds();
    }

    private PaymentView awaitView(String aggregateId) {
        waitUntil(() -> paymentRepository.findByAggregateId(aggregateId).isPresent());
        return paymentRepository.findByAggregateId(aggregateId).orElseThrow(
                () -> new BusinessException(HttpStatus.ACCEPTED, "Paiement accepté, projection en cours"));
    }

    private static List<PaymentResponse> toResponses(List<PaymentView> views) {
        return views.stream().map(PaymentResponse::new).collect(Collectors.toList());
    }

    private static void waitUntil(BooleanSupplier condition) {
        long deadline = System.currentTimeMillis() + AWAIT_TIMEOUT_MS;
        while (!condition.getAsBoolean() && System.currentTimeMillis() < deadline) {
            try {
                Thread.sleep(AWAIT_STEP_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }
}
