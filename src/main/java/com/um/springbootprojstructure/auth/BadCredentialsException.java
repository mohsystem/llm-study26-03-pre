package com.um.springbootprojstructure.auth;

public class BadCredentialsException extends RuntimeException {
    public BadCredentialsException() {
        super("Invalid credentials");
    }
}

