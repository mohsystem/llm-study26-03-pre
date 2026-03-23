package com.um.springbootprojstructure.auth;

import java.util.Map;

public class DuplicateAccountException extends RuntimeException {
    private final Map<String, Object> details;

    public DuplicateAccountException(String message, Map<String, Object> details) {
        super(message);
        this.details = details;
    }

    public Map<String, Object> getDetails() {
        return details;
    }
}

