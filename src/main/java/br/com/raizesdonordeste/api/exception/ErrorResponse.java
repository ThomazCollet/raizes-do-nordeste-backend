package br.com.raizesdonordeste.api.exception;

import java.time.Instant;
import java.util.List;

public record ErrorResponse(
        String error,
        String message,
        List<ErrorDetail> details,
        Instant timestamp,
        String path,
        String requestId
) {

    public ErrorResponse {
        details = details != null ? List.copyOf(details) : List.of();
    }

    public static ErrorResponse of(String error,
                                   String message,
                                   List<ErrorDetail> details,
                                   Instant timestamp,
                                   String path,
                                   String requestId) {
        return new ErrorResponse(error, message, details, timestamp, path, requestId);
    }
}
