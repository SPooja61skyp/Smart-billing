package com.smartbilling.service;

import com.smartbilling.dto.ProductPageResponse;
import com.smartbilling.dto.ProductRequest;
import com.smartbilling.dto.ProductResponse;
import com.smartbilling.entity.Product;
import com.smartbilling.exception.ConflictException;
import com.smartbilling.exception.ResourceNotFoundException;
import com.smartbilling.repository.ProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        String barcode = request.barcode().trim();

        if (productRepository.existsByBarcode(barcode)) {
            throw new ConflictException(
                    "This barcode is already assigned to a product"
            );
        }

        Product product = new Product(
                request.name().trim(),
                barcode,
                request.price(),
                request.gstPercent(),
                request.minStock()
        );

        Product savedProduct = productRepository.saveAndFlush(product);

        return toResponse(savedProduct);
    }

    public ProductPageResponse search(String query, int page, int size) {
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

        String searchText = query.trim();

        if (searchText.length() > 150) {
            throw new IllegalArgumentException(
                    "Search text must not exceed 150 characters"
            );
        }

        PageRequest pageRequest = PageRequest.of(
                page,
                size,
                Sort.by("name").ascending()
                        .and(Sort.by("id").ascending())
        );

        Page<Product> products = productRepository.searchActiveProducts(
                searchText,
                pageRequest
        );

        List<ProductResponse> content = products.getContent()
                .stream()
                .map(this::toResponse)
                .toList();

        return new ProductPageResponse(
                content,
                products.getNumber(),
                products.getSize(),
                products.getTotalElements(),
                products.getTotalPages()
        );
    }

    public ProductResponse getById(Long id) {
        return toResponse(findActiveProduct(id));
    }

    public ProductResponse getByBarcode(String barcode) {
        Product product = productRepository
                .findByBarcodeAndActiveTrue(barcode.trim())
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found for this barcode"
                        ));

        return toResponse(product);
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = findActiveProduct(id);
        String barcode = request.barcode().trim();

        if (productRepository.existsByBarcodeAndIdNot(barcode, id)) {
            throw new ConflictException(
                    "This barcode is already assigned to another product"
            );
        }

        product.updateDetails(
                request.name().trim(),
                barcode,
                request.price(),
                request.gstPercent(),
                request.minStock()
        );

        productRepository.flush();

        return toResponse(product);
    }

    @Transactional
    public void delete(Long id) {
        Product product = findActiveProduct(id);

        if (product.getStockQty() != 0) {
            throw new ConflictException(
                    "A product with remaining stock cannot be deleted"
            );
        }

        product.deactivate();
        productRepository.flush();
    }

    private Product findActiveProduct(Long id) {
        return productRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Product not found with id: " + id
                        ));
    }

    private ProductResponse toResponse(Product product) {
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