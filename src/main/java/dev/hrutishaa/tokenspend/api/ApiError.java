package dev.hrutishaa.tokenspend.api;

import java.util.List;

public record ApiError(String error, String message, List<ApiFieldError> details) {

    public ApiError {
        details = details == null ? List.of() : List.copyOf(details);
    }

    public record ApiFieldError(String field, String message) {
    }
}
