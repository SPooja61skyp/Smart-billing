package com.smartbilling.repository;

import com.smartbilling.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findByIdAndActiveTrue(Long id);

    Optional<Product> findByBarcodeAndActiveTrue(String barcode);

    boolean existsByBarcode(String barcode);

    boolean existsByBarcodeAndIdNot(String barcode, Long id);

    @Query("""
            SELECT p
            FROM Product p
            WHERE p.active = true
              AND (
                  :query = ''
                  OR LOCATE(LOWER(:query), LOWER(p.name)) > 0
                  OR LOCATE(:query, p.barcode) > 0
              )
            """)
    Page<Product> searchActiveProducts(
            @Param("query") String query,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p
            FROM Product p
            WHERE p.id = :id AND p.active = true
            """)
    Optional<Product> findActiveByIdForUpdate(
            @Param("id") Long id
    );

    @Query("""
            SELECT p
            FROM Product p
            WHERE p.active = true
              AND p.stockQty <= p.minStock
            """)
    Page<Product> findLowStockProducts(Pageable pageable);
}