package org.allright.servernotification.global.exception;

import java.time.OffsetDateTime;
import java.util.List;

public record ErrorResponse(
        int status,
        String code,
        String message,
        List<FieldViolation> errors,
        String traceId,
        OffsetDateTime timestamp
) {
    public record FieldViolation(String field, String reason) {
    }
}
