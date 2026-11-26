package com.smartbilling.exception;

public class InvoiceGenerationException extends RuntimeException {

    public InvoiceGenerationException(Throwable cause) {
        super("Unable to generate invoice", cause);
    }
}