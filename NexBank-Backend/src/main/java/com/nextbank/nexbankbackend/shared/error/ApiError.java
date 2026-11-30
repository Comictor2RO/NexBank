package com.nextbank.nexbankbackend.shared.error;

import com.fasterxml.jackson.annotation.JsonInclude;
import org.springframework.http.HttpStatus;

import java.util.List;

@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(int status, String error, String message, List<FieldError> fieldErrors) {

    public record FieldError(String field, String message) {}

    public static ApiError of(HttpStatus status, String message) {
        return new ApiError(status.value(), status.getReasonPhrase(), message, List.of());
    }

    public static ApiError of(HttpStatus status, String message, List<FieldError> fieldErrors) {
        return new ApiError(status.value(), status.getReasonPhrase(), message, fieldErrors);
    }
}
