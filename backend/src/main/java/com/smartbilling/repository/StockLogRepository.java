package com.smartbilling.repository;

import com.smartbilling.entity.StockLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StockLogRepository extends JpaRepository<StockLog, Long> {

    Page<StockLog> findByProductId(
            Long productId,
            Pageable pageable
    );
}