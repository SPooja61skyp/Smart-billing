package com.smartbilling.service;

import com.smartbilling.dto.MonthlySalesResponse;
import com.smartbilling.dto.TodaySalesResponse;
import com.smartbilling.dto.TopSellingProductResponse;
import com.smartbilling.repository.DashboardRepository;
import com.smartbilling.repository.DashboardRepository.SalesTotals;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class DashboardService {

    private static final ZoneId SHOP_ZONE =
            ZoneId.of("Asia/Kolkata");

    private final DashboardRepository dashboardRepository;

    public DashboardService(
            DashboardRepository dashboardRepository
    ) {
        this.dashboardRepository = dashboardRepository;
    }

    public TodaySalesResponse getTodaySales() {
        LocalDate today = LocalDate.now(SHOP_ZONE);

        Instant start = startOfDay(today);
        Instant end = startOfDay(today.plusDays(1));

        SalesTotals totals =
                dashboardRepository.findSalesTotals(start, end);

        return new TodaySalesResponse(
                today,
                totals.billCount(),
                totals.salesTotal()
        );
    }

    public List<MonthlySalesResponse> getMonthlySales(int year) {
        if (year < 2000 || year > 2100) {
            throw new IllegalArgumentException(
                    "Year must be between 2000 and 2100"
            );
        }

        List<MonthlySalesResponse> results = new ArrayList<>();

        for (int month = 1; month <= 12; month++) {
            YearMonth yearMonth = YearMonth.of(year, month);

            Instant start = startOfDay(yearMonth.atDay(1));

            Instant end = startOfDay(
                    yearMonth.plusMonths(1).atDay(1)
            );

            SalesTotals totals =
                    dashboardRepository.findSalesTotals(start, end);

            results.add(new MonthlySalesResponse(
                    year,
                    month,
                    totals.billCount(),
                    totals.salesTotal()
            ));
        }

        return results;
    }

    public List<TopSellingProductResponse> getTopProducts(
            LocalDate from,
            LocalDate to,
            int limit
    ) {
        if (from == null || to == null) {
            throw new IllegalArgumentException(
                    "Both from and to dates are required"
            );
        }

        if (from.isAfter(to)) {
            throw new IllegalArgumentException(
                    "From date must be on or before to date"
            );
        }

        long numberOfDays = ChronoUnit.DAYS.between(from, to) + 1;

        if (numberOfDays > 366) {
            throw new IllegalArgumentException(
                    "Date range must not exceed 366 days"
            );
        }

        if (limit < 1 || limit > 20) {
            throw new IllegalArgumentException(
                    "Limit must be between 1 and 20"
            );
        }

        Instant start = startOfDay(from);

        // Include the entire 'to' date by excluding the next midnight.
        Instant end = startOfDay(to.plusDays(1));

        return dashboardRepository.findTopProducts(
                start,
                end,
                limit
        );
    }

    private Instant startOfDay(LocalDate date) {
        return date.atStartOfDay(SHOP_ZONE).toInstant();
    }
}