package com.smartbilling.entity;

import com.smartbilling.exception.ConflictException;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Entity
@Table(name = "products")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(nullable = false, unique = true, length = 50)
    private String barcode;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "gst_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal gstPercent;

    @Column(name = "stock_qty", nullable = false)
    private int stockQty;

    @Column(name = "min_stock", nullable = false)
    private int minStock;

    @Column(nullable = false)
    private boolean active;

    @Version
    @Column(nullable = false)
    private Long version;

    public Product(
            String name,
            String barcode,
            BigDecimal price,
            BigDecimal gstPercent,
            int minStock
    ) {
        this.name = name;
        this.barcode = barcode;
        this.price = price;
        this.gstPercent = gstPercent;
        this.minStock = minStock;
        this.stockQty = 0;
        this.active = true;
    }

    public void updateDetails(
            String name,
            String barcode,
            BigDecimal price,
            BigDecimal gstPercent,
            int minStock
    ) {
        this.name = name;
        this.barcode = barcode;
        this.price = price;
        this.gstPercent = gstPercent;
        this.minStock = minStock;
    }

    public void deactivate() {
        this.active = false;
    }

    public void reduceStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Sale quantity must be greater than zero"
            );
        }

        if (quantity > stockQty) {
            throw new ConflictException(
                    "Insufficient stock for " + name
                            + ". Available: " + stockQty
                            + ", requested: " + quantity
            );
        }

        stockQty -= quantity;
    }

    public void addStock(int quantity) {
        if (quantity <= 0) {
            throw new IllegalArgumentException(
                    "Added quantity must be greater than zero"
            );
        }

        long updatedStock = (long) stockQty + quantity;

        if (updatedStock > Integer.MAX_VALUE) {
            throw new ConflictException(
                    "Stock quantity exceeds the supported maximum"
            );
        }

        stockQty = (int) updatedStock;
    }
}