package com.BlueMoon.backend.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
public class Payment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "charge_id", nullable = false)
    private ApartmentCharge charge;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recorded_by", nullable = false)
    private User recordedBy;

    @Column(name = "receipt_no", nullable = false, unique = true)
    private String receiptNo;

    @Column(nullable = false, precision = 18, scale = 0)
    private BigDecimal amount;

    @Column(name = "paid_at")
    private LocalDateTime paidAt;

    @Column(nullable = false)
    private String method;

    @Column(nullable = false)
    private String status;

    @Column(name = "transaction_ref", unique = true)
    private String transactionRef;

    @Column(name = "voided_transaction_ref", length = 120)
    private String voidedTransactionRef;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public ApartmentCharge getCharge() { return charge; }
    public void setCharge(ApartmentCharge charge) { this.charge = charge; }

    public User getRecordedBy() { return recordedBy; }
    public void setRecordedBy(User recordedBy) { this.recordedBy = recordedBy; }

    public String getReceiptNo() { return receiptNo; }
    public void setReceiptNo(String receiptNo) { this.receiptNo = receiptNo; }

    public BigDecimal getAmount() { return amount; }
    public void setAmount(BigDecimal amount) { this.amount = amount; }

    public LocalDateTime getPaidAt() { return paidAt; }
    public void setPaidAt(LocalDateTime paidAt) { this.paidAt = paidAt; }

    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getTransactionRef() { return transactionRef; }
    public void setTransactionRef(String transactionRef) { this.transactionRef = transactionRef; }

    public String getOriginalTransactionRef() {
        return voidedTransactionRef == null ? transactionRef : voidedTransactionRef;
    }

    public void voidAdminEntry() {
        status = "VOID";
        voidedTransactionRef = transactionRef;
        transactionRef = null;
    }
}
