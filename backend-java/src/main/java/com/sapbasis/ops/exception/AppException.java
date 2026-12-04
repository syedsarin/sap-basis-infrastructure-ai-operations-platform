package com.sapbasis.ops.exception;

import java.util.Map;
import org.springframework.http.HttpStatus;

/**
 * Domain/application exception carrying an explicit HTTP status and standardized error code.
 */
public class AppException extends RuntimeException {

    private final HttpStatus status;
    private final String code;
    private final Map<String, Object> details;

    public AppException(HttpStatus status, String code, String message) {
        this(status, code, message, Map.of());
    }

    public AppException(HttpStatus status, String code, String message, Map<String, Object> details) {
        super(message);
        this.status = status;
        this.code = code;
        this.details = details == null ? Map.of() : Map.copyOf(details);
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getCode() {
        return code;
    }

    public Map<String, Object> getDetails() {
        return details;
    }
}
