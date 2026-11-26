package com.smartbilling.exception;

import com.smartbilling.dto.ApiErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;

@RestControllerAdvice
public class InvoiceExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(InvoiceExceptionHandler.class);

    @ExceptionHandler(InvoiceGenerationException.class)
    public ResponseEntity<ApiErrorResponse> handleInvoiceError(
            InvoiceGenerationException exception,
            HttpServletRequest request
    ) {
        log.error("Invoice generation failed", exception);

        ApiErrorResponse response = new ApiErrorResponse(
                Instant.now(),
                HttpStatus.INTERNAL_SERVER_ERROR.value(),
                "Unable to generate invoice. Please try again.",
                request.getRequestURI()
        );

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .contentType(MediaType.APPLICATION_JSON)
                .body(response);
    }
}