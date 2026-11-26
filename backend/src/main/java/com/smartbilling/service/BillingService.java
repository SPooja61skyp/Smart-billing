package com.smartbilling.service;

import com.smartbilling.dto.BillItemRequest;
import com.smartbilling.dto.BillItemResponse;
import com.smartbilling.dto.BillResponse;
import com.smartbilling.dto.CreateBillRequest;
import com.smartbilling.entity.Bill;
import com.smartbilling.entity.BillItem;
import com.smartbilling.entity.Product;
import com.smartbilling.entity.Role;
import com.smartbilling.entity.StockLog;
import com.smartbilling.entity.User;
import com.smartbilling.exception.ConflictException;
import com.smartbilling.exception.ResourceNotFoundException;
import com.smartbilling.repository.BillItemRepository;
import com.smartbilling.repository.BillRepository;
import com.smartbilling.repository.ProductRepository;
import com.smartbilling.repository.StockLogRepository;
import com.smartbilling.repository.UserRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class BillingService {

    private static final BigDecimal ZERO = new BigDecimal("0.00");

    private final BillRepository billRepository;
    private final BillItemRepository billItemRepository;
    private final ProductRepository productRepository;
    private final StockLogRepository stockLogRepository;
    private final UserRepository userRepository;

    public BillingService(
            BillRepository billRepository,
            BillItemRepository billItemRepository,
            ProductRepository productRepository,
            StockLogRepository stockLogRepository,
            UserRepository userRepository
    ) {
        this.billRepository = billRepository;
        this.billItemRepository = billItemRepository;
        this.productRepository = productRepository;
        this.stockLogRepository = stockLogRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public BillResponse create(CreateBillRequest request, String email) {
        User cashier = findUser(email);

        if (billRepository.existsByRequestId(request.requestId())) {
            throw new ConflictException(
                    "This request ID has already been used for a bill"
            );
        }

        Set<Long> productIds = new HashSet<>();

        for (BillItemRequest item : request.items()) {
            if (!productIds.add(item.productId())) {
                throw new IllegalArgumentException(
                        "Duplicate product ID in cart: " + item.productId()
                );
            }
        }

        // Consistent lock order reduces deadlock risk across multi-product bills.
        List<BillItemRequest> orderedItems = request.items()
                .stream()
                .sorted(Comparator.comparing(BillItemRequest::productId))
                .toList();

        List<PricedItem> pricedItems = new ArrayList<>();

        BigDecimal subtotal = ZERO;
        BigDecimal totalDiscount = ZERO;
        BigDecimal gstTotal = ZERO;

        for (BillItemRequest item : orderedItems) {
            Product product = productRepository
                    .findActiveByIdForUpdate(item.productId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Active product not found: " + item.productId()
                    ));

            product.reduceStock(item.quantity());

            BigDecimal lineSubtotal = product.getPrice()
                    .multiply(BigDecimal.valueOf(item.quantity()))
                    .setScale(2, RoundingMode.HALF_UP);

            BigDecimal lineDiscount = percentageOf(
                    lineSubtotal,
                    request.discountPercent()
            );

            BigDecimal taxableAmount = lineSubtotal.subtract(lineDiscount);

            BigDecimal lineGst = percentageOf(
                    taxableAmount,
                    product.getGstPercent()
            );

            BigDecimal lineTotal = taxableAmount.add(lineGst);

            pricedItems.add(new PricedItem(
                    product,
                    item.quantity(),
                    lineSubtotal,
                    lineDiscount,
                    lineGst,
                    lineTotal
            ));

            subtotal = subtotal.add(lineSubtotal);
            totalDiscount = totalDiscount.add(lineDiscount);
            gstTotal = gstTotal.add(lineGst);
        }

        BigDecimal grandTotal = subtotal
                .subtract(totalDiscount)
                .add(gstTotal);

        Bill bill = new Bill(
                request.requestId(),
                cashier.getId(),
                subtotal,
                gstTotal,
                totalDiscount,
                grandTotal
        );

        billRepository.saveAndFlush(bill);

        List<BillItem> billItems = new ArrayList<>();
        List<StockLog> stockLogs = new ArrayList<>();

        for (PricedItem item : pricedItems) {
            billItems.add(new BillItem(
                    bill.getId(),
                    item.product(),
                    item.quantity(),
                    item.subtotal(),
                    item.discount(),
                    item.gstAmount(),
                    item.lineTotal()
            ));

            stockLogs.add(new StockLog(
                    item.product().getId(),
                    -item.quantity(),
                    "SALE bill:" + bill.getId()
            ));
        }

        billItemRepository.saveAllAndFlush(billItems);
        stockLogRepository.saveAllAndFlush(stockLogs);

        return toResponse(bill, billItems);
    }

    @Transactional(readOnly = true)
    public BillResponse getById(Long id, String email) {
        User user = findUser(email);

        Bill bill = billRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Bill not found"));

        if (user.getRole() != Role.ADMIN
                && !bill.getCashierId().equals(user.getId())) {
            throw new ResourceNotFoundException("Bill not found");
        }

        List<BillItem> items = billItemRepository
                .findByBillIdOrderByIdAsc(id);

        return toResponse(bill, items);
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new BadCredentialsException("Account no longer exists"));
    }

    private BigDecimal percentageOf(
            BigDecimal amount,
            BigDecimal percentage
    ) {
        return amount.multiply(percentage)
                .movePointLeft(2)
                .setScale(2, RoundingMode.HALF_UP);
    }

    private BillResponse toResponse(Bill bill, List<BillItem> items) {
        List<BillItemResponse> itemResponses = items.stream()
                .map(item -> new BillItemResponse(
                        item.getProductId(),
                        item.getProductName(),
                        item.getBarcode(),
                        item.getQuantity(),
                        item.getPrice(),
                        item.getGstPercent(),
                        item.getSubtotal(),
                        item.getDiscount(),
                        item.getGstAmount(),
                        item.getLineTotal()
                ))
                .toList();

        return new BillResponse(
                bill.getId(),
                bill.getRequestId(),
                bill.getBillDate(),
                bill.getCashierId(),
                bill.getSubtotal(),
                bill.getGstTotal(),
                bill.getDiscount(),
                bill.getGrandTotal(),
                itemResponses
        );
    }

    private record PricedItem(
            Product product,
            int quantity,
            BigDecimal subtotal,
            BigDecimal discount,
            BigDecimal gstAmount,
            BigDecimal lineTotal
    ) {
    }
}