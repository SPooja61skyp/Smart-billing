package com.smartbilling.service;

import com.smartbilling.dto.HealthResponse;
import com.smartbilling.repository.HealthRepository;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.stereotype.Service;

@Service
public class HealthService {

    private final HealthRepository healthRepository;

    public HealthService(HealthRepository healthRepository) {
        this.healthRepository = healthRepository;
    }

    public HealthResponse checkHealth() {
        if (!healthRepository.isDatabaseReachable()) {
            throw new DataAccessResourceFailureException(
                    "Database connectivity check failed"
            );
        }

        return new HealthResponse(
                "UP",
                "CONNECTED",
                "Smart Billing backend is running"
        );
    }
}