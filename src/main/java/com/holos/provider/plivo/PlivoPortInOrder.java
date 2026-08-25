package com.holos.provider.plivo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "plivo_port_in_order")
public class PlivoPortInOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "order_reference", nullable = false, unique = true, updatable = false, length = 64)
    private String orderReference;
    @Column(name = "tenant_id", nullable = false, updatable = false, length = 80)
    private String tenantId;
    @Column(name = "country_iso", nullable = false, updatable = false, length = 2)
    private String countryIso;
    @Column(name = "numbers_csv", nullable = false, updatable = false, length = 4000)
    private String numbersCsv;
    @Column(name = "loa_document_ref", nullable = false, length = 500)
    private String loaDocumentRef;
    @Column(name = "invoice_document_ref", length = 500)
    private String invoiceDocumentRef;
    @Column(name = "carrier_account_ref", length = 160)
    private String carrierAccountRef;
    @Column(name = "pin_present", nullable = false)
    private boolean pinPresent;
    @Column(name = "requested_date")
    private LocalDate requestedDate;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 28)
    private PlivoPortInStatus status;
    @Column(length = 1000)
    private String notes;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected PlivoPortInOrder() { }

    public PlivoPortInOrder(String tenantId, String countryIso, String numbersCsv, String loaDocumentRef,
                            String invoiceDocumentRef, String carrierAccountRef, boolean pinPresent,
                            LocalDate requestedDate) {
        this.tenantId = Objects.requireNonNull(tenantId);
        this.countryIso = Objects.requireNonNull(countryIso).toUpperCase();
        this.numbersCsv = Objects.requireNonNull(numbersCsv);
        this.loaDocumentRef = Objects.requireNonNull(loaDocumentRef);
        this.invoiceDocumentRef = invoiceDocumentRef;
        this.carrierAccountRef = carrierAccountRef;
        this.pinPresent = pinPresent;
        this.requestedDate = requestedDate;
        this.status = PlivoPortInStatus.READY_FOR_SUBMISSION;
    }

    @PrePersist void prePersist() { orderReference = "port_" + UUID.randomUUID(); createdAt = Instant.now(); updatedAt = createdAt; }
    public void submit() { require(PlivoPortInStatus.READY_FOR_SUBMISSION); status = PlivoPortInStatus.SUBMITTED_TO_PLIVO; touch(); }
    public void setStatus(PlivoPortInStatus status) { this.status = Objects.requireNonNull(status); touch(); }
    public void cancel() { if (status == PlivoPortInStatus.COMPLETED) throw new IllegalStateException("Completed port orders cannot be cancelled."); status = PlivoPortInStatus.CANCELLED; touch(); }
    private void require(PlivoPortInStatus expected) { if (status != expected) throw new IllegalStateException("Port order is " + status + ", expected " + expected + "."); }
    private void touch() { updatedAt = Instant.now(); }
    public Long getId() { return id; }
    public String getOrderReference() { return orderReference; }
    public String getTenantId() { return tenantId; }
    public String getCountryIso() { return countryIso; }
    public String getNumbersCsv() { return numbersCsv; }
    public String getLoaDocumentRef() { return loaDocumentRef; }
    public String getInvoiceDocumentRef() { return invoiceDocumentRef; }
    public String getCarrierAccountRef() { return carrierAccountRef; }
    public boolean isPinPresent() { return pinPresent; }
    public LocalDate getRequestedDate() { return requestedDate; }
    public PlivoPortInStatus getStatus() { return status; }
    public String getNotes() { return notes; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
