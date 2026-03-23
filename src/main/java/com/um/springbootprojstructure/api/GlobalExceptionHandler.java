package com.um.springbootprojstructure.api;

import com.um.springbootprojstructure.user.UserNotFoundException;
import com.um.springbootprojstructure.auth.BadCredentialsException;
import com.um.springbootprojstructure.auth.DuplicateAccountException;
import com.um.springbootprojstructure.auth.UnauthorizedException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<ApiError>> onValidation(MethodArgumentNotValidException ex) {
        List<Map<String, Object>> fields = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(this::fieldErrorToMap)
                .toList();

        ApiError err = ApiError.of("validation_error", Map.of("fields", fields));
        return ResponseEntity.badRequest().body(ApiResponse.fail("VALIDATION_ERROR", "Request validation failed", err));
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<ApiError>> onConstraintViolation(ConstraintViolationException ex) {
        ApiError err = ApiError.of("constraint_violation", Map.of("message", ex.getMessage()));
        return ResponseEntity.badRequest().body(ApiResponse.fail("VALIDATION_ERROR", "Request validation failed", err));
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiResponse<ApiError>> onUserNotFound(UserNotFoundException ex) {
        ApiError err = ApiError.of("not_found", Map.of("message", ex.getMessage()));
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiResponse.fail("NOT_FOUND", "Resource not found", err));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiResponse<ApiError>> onBadRequest(IllegalArgumentException ex) {
        ApiError err = ApiError.of("bad_request", Map.of("message", ex.getMessage()));
        return ResponseEntity.badRequest().body(ApiResponse.fail("BAD_REQUEST", ex.getMessage(), err));
    }

    @ExceptionHandler(DuplicateAccountException.class)
    public ResponseEntity<ApiResponse<ApiError>> onDuplicateAccount(DuplicateAccountException ex) {
        ApiError err = ApiError.of("duplicate_account", ex.getDetails());
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(ApiResponse.fail("DUPLICATE_ACCOUNT", ex.getMessage(), err));
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<ApiError>> onBadCredentials(BadCredentialsException ex) {
        ApiError err = ApiError.of("bad_credentials", Map.of("message", ex.getMessage()));
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.fail("AUTH_FAILED", ex.getMessage(), err));
    }

    @ExceptionHandler(UnauthorizedException.class)
    public ResponseEntity<ApiResponse<ApiError>> onUnauthorized(UnauthorizedException ex) {
        ApiError err = ApiError.of("unauthorized", Map.of("message", ex.getMessage()));
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(ApiResponse.fail("UNAUTHORIZED", ex.getMessage(), err));
    }

    @ExceptionHandler(OperationRejectedException.class)
    public ResponseEntity<ApiResponse<ApiError>> onRejected(OperationRejectedException ex) {
        ApiError err = ApiError.of("operation_rejected", ex.getDetails());
        return ResponseEntity.status(ex.getStatus())
                .body(ApiResponse.fail(ex.getCode(), ex.getMessage(), err));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<ApiError>> onUnhandled(Exception ex) {
        ApiError err = ApiError.of("internal_error", Map.of("message", "Unexpected error"));
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ApiResponse.fail("INTERNAL_ERROR", "Unexpected error", err));
    }

    private Map<String, Object> fieldErrorToMap(FieldError fe) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("field", fe.getField());
        m.put("rejectedValue", fe.getRejectedValue());
        m.put("message", fe.getDefaultMessage());
        return m;
    }
}

