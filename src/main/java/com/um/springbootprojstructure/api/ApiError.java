package com.um.springbootprojstructure.api;

import java.util.Map;

public record ApiError(
        String type,
        Map<String, Object> details
) {
    public static ApiError of(String type, Map<String, Object> details) {
        return new ApiError(type, details);
    }
}

