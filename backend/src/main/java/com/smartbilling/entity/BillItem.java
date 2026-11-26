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

@Entity
@Table(name = "bill_items")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class BillItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bill_id", nullable = false)
    private Long billId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "product_name", nullable = false, length = 150)
    private String productName;

    @Column(nullable = false, length = 50)
    private String barcode;

    @Column(nullable = false)
    private int quantity;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Column(name = "gst_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal gstPercent;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal discount;

    @Column(name = "gst_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal gstAmount;

    @Column(name = "line_total", nullable = false, precision = 19, scale = 2)
    private BigDecimal lineTotal;

    public BillItem(
            Long billId,
            Product product,
            int quantity,
            BigDecimal subtotal,
            BigDecimal discount,
            BigDecimal gstAmount,
            BigDecimal lineTotal
    ) {
        this.billId = billId;
        this.productId = product.getId();
        this.productName = product.getName();
        this.barcode = product.getBarcode();
        this.quantity = quantity;
        this.price = product.getPrice();
        this.gstPercent = product.getGstPercent();
        this.subtotal = subtotal;
        this.discount = discount;
        this.gstAmount = gstAmount;
        this.lineTotal = lineTotal;
    }
}