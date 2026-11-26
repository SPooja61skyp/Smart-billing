package com.smartbilling.repository;

import com.smartbilling.dto.TopSellingProductResponse;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

@Repository
public class DashboardRepository {

    private final EntityManager entityManager;

    public DashboardRepository(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public SalesTotals findSalesTotals(
            Instant start,
            Instant end
    ) {
        Object[] result = entityManager.createQuery("""
                select count(b.id), sum(b.grandTotal)
                from Bill b
                where b.billDate >= :start
                  and b.billDate < :end
                """, Object[].class)
                .setParameter("start", start)
                .setParameter("end", end)
                .getSingleResult();

        long billCount = ((Number) result[0]).longValue();

        BigDecimal salesTotal = result[1] == null
                ? new BigDecimal("0.00")
                : (BigDecimal) result[1];

        return new SalesTotals(billCount, salesTotal);
    }

    public List<TopSellingProductResponse> findTopProducts(
            Instant start,
            Instant end,
            int limit
    ) {
        List<Object[]> rows = entityManager.createQuery("""
                select p.id,
                       p.name,
                       sum(i.quantity),
                       sum(i.lineTotal)
                from BillItem i, Bill b, Product p
                where i.billId = b.id
                  and i.productId = p.id
                  and b.billDate >= :start
                  and b.billDate < :end
                group by p.id, p.name
                order by sum(i.quantity) desc, p.id asc
                """, Object[].class)
                .setParameter("start", start)
                .setParameter("end", end)
                .setMaxResults(limit)
                .getResultList();

        return rows.stream()
                .map(row -> new TopSellingProductResponse(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        ((Number) row[2]).longValue(),
                        (BigDecimal) row[3]
                ))
                .toList();
    }

    public record SalesTotals(
            long billCount,
            BigDecimal salesTotal
    ) {
    }
}