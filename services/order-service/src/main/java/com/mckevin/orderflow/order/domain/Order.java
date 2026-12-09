package com.mckevin.orderflow.order.domain;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Agrégat Commande : porte la machine à états de la saga.
 * Aucune dépendance technique : il ne connaît ni Spring, ni Kafka, ni la base de données.
 */
public final class Order {

    private final OrderId id;
    private final CustomerId customerId;
    private final OfferCode offerCode;
    private final InstallationAddress address;
    private final Instant placedAt;
    private final List<OrderStatus> history = new ArrayList<>();
    private OrderStatus status;
    private LineId lineId;
    private InvoiceId invoiceId;
    private String failureReason;

    private Order(OrderId id, CustomerId customerId, OfferCode offerCode,
                  InstallationAddress address, Instant placedAt) {
        this.id = Objects.requireNonNull(id);
        this.customerId = Objects.requireNonNull(customerId);
        this.offerCode = Objects.requireNonNull(offerCode);
        this.address = Objects.requireNonNull(address);
        this.placedAt = Objects.requireNonNull(placedAt);
        moveTo(OrderStatus.PENDING_ELIGIBILITY);
    }

    public static Order place(OrderId id, CustomerId customerId, OfferCode offerCode,
                              InstallationAddress address, Instant placedAt) {
        return new Order(id, customerId, offerCode, address, placedAt);
    }

    /**
     * Reconstitue une commande depuis la persistance, sans rejouer les transitions.
     * L'historique doit commencer par PENDING_ELIGIBILITY et finir par l'état courant.
     */
    public static Order restore(OrderId id, CustomerId customerId, OfferCode offerCode,
                                InstallationAddress address, Instant placedAt, List<OrderStatus> history,
                                LineId lineId, InvoiceId invoiceId, String failureReason) {
        if (history == null || history.isEmpty() || history.getFirst() != OrderStatus.PENDING_ELIGIBILITY) {
            throw new IllegalArgumentException("Historique de commande invalide : " + history);
        }
        Order order = new Order(id, customerId, offerCode, address, placedAt);
        order.history.clear();
        order.history.addAll(history);
        order.status = history.getLast();
        order.lineId = lineId;
        order.invoiceId = invoiceId;
        order.failureReason = failureReason;
        return order;
    }

    public void confirmEligibility() {
        requireStatus(OrderStatus.PENDING_ELIGIBILITY, "confirmer l'éligibilité");
        moveTo(OrderStatus.PENDING_PROVISIONING);
    }

    public void refuseEligibility(String reason) {
        requireStatus(OrderStatus.PENDING_ELIGIBILITY, "refuser l'éligibilité");
        fail(OrderStatus.REJECTED, reason);
    }

    public void markProvisioned(LineId provisionedLine) {
        requireStatus(OrderStatus.PENDING_PROVISIONING, "enregistrer le provisioning");
        this.lineId = Objects.requireNonNull(provisionedLine);
        moveTo(OrderStatus.PENDING_BILLING);
    }

    public void failProvisioning(String reason) {
        requireStatus(OrderStatus.PENDING_PROVISIONING, "enregistrer l'échec du provisioning");
        fail(OrderStatus.CANCELLED, reason);
    }

    public void markBilled(InvoiceId invoice) {
        requireStatus(OrderStatus.PENDING_BILLING, "enregistrer la facturation");
        this.invoiceId = Objects.requireNonNull(invoice);
        moveTo(OrderStatus.COMPLETED);
    }

    /** La facturation a échoué : la ligne déjà créée doit être supprimée (compensation). */
    public void failBilling(String reason) {
        requireStatus(OrderStatus.PENDING_BILLING, "enregistrer l'échec de facturation");
        this.failureReason = requireReason(reason);
        moveTo(OrderStatus.COMPENSATING);
    }

    public void markDeprovisioned() {
        requireStatus(OrderStatus.COMPENSATING, "terminer la compensation");
        moveTo(OrderStatus.CANCELLED);
    }

    public void cancelByCustomer() {
        requireStatus(OrderStatus.PENDING_ELIGIBILITY, "annuler à la demande du client");
        fail(OrderStatus.CANCELLED, "Annulée par le client");
    }

    private void fail(OrderStatus target, String reason) {
        this.failureReason = requireReason(reason);
        moveTo(target);
    }

    private static String requireReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Le motif d'échec est obligatoire");
        }
        return reason;
    }

    private void requireStatus(OrderStatus expected, String action) {
        if (status != expected) {
            throw new IllegalOrderTransitionException(id, status, action);
        }
    }

    private void moveTo(OrderStatus next) {
        this.status = next;
        this.history.add(next);
    }

    public OrderId id() { return id; }
    public CustomerId customerId() { return customerId; }
    public OfferCode offerCode() { return offerCode; }
    public InstallationAddress address() { return address; }
    public Instant placedAt() { return placedAt; }
    public OrderStatus status() { return status; }
    public List<OrderStatus> history() { return Collections.unmodifiableList(history); }
    public Optional<LineId> lineId() { return Optional.ofNullable(lineId); }
    public Optional<InvoiceId> invoiceId() { return Optional.ofNullable(invoiceId); }
    public Optional<String> failureReason() { return Optional.ofNullable(failureReason); }
}
