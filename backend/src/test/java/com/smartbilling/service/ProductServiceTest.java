package com.smartbilling.service;

import com.smartbilling.dto.ProductRequest;
import com.smartbilling.dto.ProductResponse;
import com.smartbilling.entity.Product;
import com.smartbilling.exception.ConflictException;
import com.smartbilling.exception.ResourceNotFoundException;
import com.smartbilling.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void createTrimsNameAndBarcode() {
        ProductRequest request = new ProductRequest(
                "  Test Soap  ",
                "  SOAP-TEST-01  ",
                new BigDecimal("50.00"),
                new BigDecimal("5.00"),
                5
        );

        when(productRepository.existsByBarcode("SOAP-TEST-01"))
                .thenReturn(false);

        when(productRepository.saveAndFlush(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = productService.create(request);

        assertEquals("Test Soap", response.name());
        assertEquals("SOAP-TEST-01", response.barcode());

        verify(productRepository).existsByBarcode("SOAP-TEST-01");
        verify(productRepository).saveAndFlush(any(Product.class));
    }

    @Test
    void createRejectsDuplicateBarcode() {
        ProductRequest request = new ProductRequest(
                "Test Soap",
                "SOAP-TEST-01",
                new BigDecimal("50.00"),
                new BigDecimal("5.00"),
                5
        );

        when(productRepository.existsByBarcode("SOAP-TEST-01"))
                .thenReturn(true);

        assertThrows(
                ConflictException.class,
                () -> productService.create(request)
        );

        verify(productRepository, never())
                .saveAndFlush(any(Product.class));
    }

    @Test
    void getByIdRejectsMissingProduct() {
        when(productRepository.findByIdAndActiveTrue(99L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> productService.getById(99L)
        );
    }

    @Test
    void deleteRejectsProductWithRemainingStock() {
        Product product = mock(Product.class);

        when(productRepository.findByIdAndActiveTrue(1L))
                .thenReturn(Optional.of(product));

        when(product.getStockQty()).thenReturn(8);

        assertThrows(
                ConflictException.class,
                () -> productService.delete(1L)
        );

        verify(product, never()).deactivate();
        verify(productRepository, never()).flush();
    }

    @Test
    void deleteDeactivatesProductWithZeroStock() {
        Product product = mock(Product.class);

        when(productRepository.findByIdAndActiveTrue(1L))
                .thenReturn(Optional.of(product));

        when(product.getStockQty()).thenReturn(0);

        productService.delete(1L);

        verify(product).deactivate();
        verify(productRepository).flush();
    }
}