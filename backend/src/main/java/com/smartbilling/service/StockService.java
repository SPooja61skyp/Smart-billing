package com.smartbilling.service;

import com.smartbilling.dto.ProductPageResponse;
import com.smartbilling.dto.ProductResponse;
import com.smartbilling.dto.StockAddRequest;
import com.smartbilling.dto.StockLogPageResponse;
import com.smartbilling.dto.StockLogResponse;
import com.smartbilling.entity.Product;
import com.smartbilling.entity.StockLog;
import com.smartbilling.entity.User;
import com.smartbilling.exception.ResourceNotFoundException;
import com.smartbilling.repository.ProductRepository;
import com.smartbilling.repository.StockLogRepository;
import com.smartbilling.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class StockService {

    private final ProductRepository productRepository;
    private final StockLogRepository stockLogRepository;
    private final UserRepository userRepository;

    public StockService(
            ProductRepository productRepository,
            StockLogRepository stockLogRepository,
            UserRepository userRepository
    ) {
        this.productRepository = productRepository;
        this.stockLogRepository = stockLogRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ProductResponse addStock(
            Long productId,
            StockAddRequest request,
            String email
    ) {
        User admin = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new BadCredentialsException("Account no longer exists"));

        Product product = productRepository
                .findActiveByIdForUpdate(productId)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Active product not found: " + productId
                        ));

        product.addStock(request.quantity());

        String reason = "RESTOCK admin:" + admin.getId()
                + " - " + request.reason().trim();

        StockLog stockLog = new StockLog(
                product.getId(),
                request.quantity(),
                reason
        );

        stockLogRepository.saveAndFlush(stockLog);

        return toProductResponse(product);
    }

    public ProductPageResponse getLowStock(int page, int size) {
        PageRequest pageRequest = createPageRequest(
                page,
                size,
                Sort.by("stockQty").ascending()
                        .and(Sort.by("id").ascending())
        );

        Page<Product> products = productRepository
                .findLowStockProducts(pageRequest);

        List<ProductResponse> content = products.getContent()
                .stream()
                .map(this::toProductResponse)
                .toList();

        return new ProductPageResponse(
                content,
                products.getNumber(),
                products.getSize(),
                products.getTotalElements(),
                products.getTotalPages()
        );
    }

    public StockLogPageResponse getLogs(
            Long productId,
            int page,
            int size
    ) {
        PageRequest pageRequest = createPageRequest(
                page,
                size,
                Sort.by("date").descending()
                        .and(Sort.by("id").descending())
        );

        // Administrators can still inspect logs for inactive products.
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException(
                    "Product not found: " + productId
            );
        }

        Page<StockLog> logs = stockLogRepository.findByProductId(
                productId,
                pageRequest
        );

        List<StockLogResponse> content = logs.getContent()
                .stream()
                .map(log -> new StockLogResponse(
                        log.getId(),
                        log.getProductId(),
                        log.getChangeQty(),
                        log.getReason(),
                        log.getDate()
                ))
                .toList();

        return new StockLogPageResponse(
                content,
                logs.getNumber(),
                logs.getSize(),
                logs.getTotalElements(),
                logs.getTotalPages()
        );
    }

    private PageRequest createPageRequest(
            int page,
            int size,
            Sort sort
    ) {
        if (page < 0) {
            throw new IllegalArgumentException(
                    "Page number cannot be negative"
            );
        }

        if (size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Page size must be between 1 and 100"
            );
        }

        return PageRequest.of(page, size, sort);
    }

    private ProductResponse toProductResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getBarcode(),
                product.getPrice(),
                product.getGstPercent(),
                product.getStockQty(),
                product.getMinStock()
        );
    }
}