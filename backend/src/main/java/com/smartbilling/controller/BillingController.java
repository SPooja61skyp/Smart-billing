package com.smartbilling.controller;

import com.smartbilling.dto.BillResponse;
import com.smartbilling.dto.CreateBillRequest;
import com.smartbilling.service.BillingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bills")
public class BillingController {

    private final BillingService billingService;

    public BillingController(BillingService billingService) {
        this.billingService = billingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BillResponse create(
            @Valid @RequestBody CreateBillRequest request,
            Authentication authentication
    ) {
        return billingService.create(
                request,
                authentication.getName()
        );
    }

    @GetMapping("/{id}")
    public BillResponse getById(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return billingService.getById(
                id,
                authentication.getName()
        );
    }
}