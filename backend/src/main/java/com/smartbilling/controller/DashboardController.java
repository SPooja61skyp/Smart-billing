package com.smartbilling.controller;

import com.smartbilling.dto.MonthlySalesResponse;
import com.smartbilling.dto.TodaySalesResponse;
import com.smartbilling.dto.TopSellingProductResponse;
import com.smartbilling.service.DashboardService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(
            DashboardService dashboardService
    ) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/today")
    public TodaySalesResponse getTodaySales() {
        return dashboardService.getTodaySales();
    }

    @GetMapping("/monthly")
    public List<MonthlySalesResponse> getMonthlySales(
            @RequestParam(name = "year") int year
    ) {
        return dashboardService.getMonthlySales(year);
    }

    @GetMapping("/top-products")
    public List<TopSellingProductResponse> getTopProducts(
            @RequestParam(name = "from")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate from,

            @RequestParam(name = "to")
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate to,

            @RequestParam(name = "limit", defaultValue = "5")
            int limit
    ) {
        return dashboardService.getTopProducts(
                from,
                to,
                limit
        );
    }
}