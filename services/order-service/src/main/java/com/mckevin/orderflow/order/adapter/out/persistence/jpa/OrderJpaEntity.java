package com.mckevin.orderflow.order.adapter.out.persistence.jpa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "orders")
public class OrderJpaEntity {

    @Id
    private UUID id;
    @Column(name = "customer_id", nullable = false)
    private String customerId;
    @Column(name = "offer_code", nullable = false)
    private String offerCode;
    @Column(nullable = false)
    private String street;
    @Column(name = "postal_code", nullable = false)
    private String postalCode;
    @Column(nullable = false)
    private String city;
    @Column(nullable = false)
    private String status;
    /** Historique des états, séparés par des virgules (ex. « PENDING_ELIGIBILITY,PENDING_PROVISIONING »). */
    @Column(nullable = false, length = 512)
    private String history;
    @Column(name = "line_id")
    private String lineId;
    @Column(name = "invoice_id")
    private String invoiceId;
    @Column(name = "failure_reason")
    private String failureReason;
    @Column(name = "placed_at", nullable = false)
    private Instant placedAt;
    /** Verrouillage optimiste : deux réponses concurrentes ne peuvent pas écraser l'état. */
    @Version
    private long version;

    protected OrderJpaEntity() {
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }
    public String getOfferCode() { return offerCode; }
    public void setOfferCode(String offerCode) { this.offerCode = offerCode; }
    public String getStreet() { return street; }
    public void setStreet(String street) { this.street = street; }
    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String postalCode) { this.postalCode = postalCode; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getHistory() { return history; }
    public void setHistory(String history) { this.history = history; }
    public String getLineId() { return lineId; }
    public void setLineId(String lineId) { this.lineId = lineId; }
    public String getInvoiceId() { return invoiceId; }
    public void setInvoiceId(String invoiceId) { this.invoiceId = invoiceId; }
    public String getFailureReason() { return failureReason; }
    public void setFailureReason(String failureReason) { this.failureReason = failureReason; }
    public Instant getPlacedAt() { return placedAt; }
    public void setPlacedAt(Instant placedAt) { this.placedAt = placedAt; }

    static OrderJpaEntity empty() {
        return new OrderJpaEntity();
    }
}
