package com.smartbilling.repository;

import com.smartbilling.entity.Bill;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface BillRepository extends JpaRepository<Bill, Long> {

    boolean existsByRequestId(UUID requestId);
}