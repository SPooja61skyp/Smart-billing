package com.smartbilling.controller;

import com.smartbilling.dto.ProductPageResponse;
import com.smartbilling.dto.ProductResponse;
import com.smartbilling.dto.StockAddRequest;
import com.smartbilling.dto.StockLogPageResponse;
import com.smartbilling.service.StockService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stock")
public class StockController {

    private final StockService stockService;

    public StockController(StockService stockService) {
        this.stockService = stockService;
    }

    @PostMapping("/products/{id}/add")
    public ProductResponse addStock(
            @PathVariable Long id,
            @Valid @RequestBody StockAddRequest request,
            Authentication authentication
    ) {
        return stockService.addStock(
                id,
                request,
                authentication.getName()
        );
    }

    @GetMapping("/low-stock")
    public ProductPageResponse getLowStock(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return stockService.getLowStock(page, size);
    }

    @GetMapping("/products/{id}/logs")
    public StockLogPageResponse getLogs(
            @PathVariable Long id,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return stockService.getLogs(id, page, size);
    }
}