package com.smartbilling.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "bills")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Bill {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "request_id", nullable = false, unique = true)
    private UUID requestId;

    @Column(name = "bill_date", nullable = false)
    private Instant billDate;

    @Column(name = "cashier_id", nullable = false)
    private Long cashierId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal subtotal;

    @Column(name = "gst_total", nullable = false, precision = 19, scale = 2)
    private BigDecimal gstTotal;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal discount;

    @Column(name = "grand_total", nullable = false, precision = 19, scale = 2)
    private BigDecimal grandTotal;

    public Bill(
            UUID requestId,
            Long cashierId,
            BigDecimal subtotal,
            BigDecimal gstTotal,
            BigDecimal discount,
            BigDecimal grandTotal
    ) {
        this.requestId = requestId;
        this.billDate = Instant.now();
        this.cashierId = cashierId;
        this.subtotal = subtotal;
        this.gstTotal = gstTotal;
        this.discount = discount;
        this.grandTotal = grandTotal;
    }
}