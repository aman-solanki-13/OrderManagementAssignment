package com.office.orders.exception;

public class ApiException extends RuntimeException {
    public ApiException(String message) {
        super(message);
    }
}
