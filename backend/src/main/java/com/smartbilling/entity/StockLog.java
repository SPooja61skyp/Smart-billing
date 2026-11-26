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

import java.time.Instant;

@Entity
@Table(name = "stock_logs")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StockLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "change_qty", nullable = false)
    private int changeQty;

    @Column(nullable = false, length = 200)
    private String reason;

    @Column(nullable = false)
    private Instant date;

    public StockLog(Long productId, int changeQty, String reason) {
        this.productId = productId;
        this.changeQty = changeQty;
        this.reason = reason;
        this.date = Instant.now();
    }
}