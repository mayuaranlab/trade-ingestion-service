package com.tms.ingestion.exception;

import com.tms.ingestion.service.TradeValidationService.ValidationError;
import lombok.Getter;

import java.util.List;

/**
 * Exception thrown when trade validation fails.
 */
@Getter
public class TradeValidationException extends RuntimeException {

    private final List<ValidationError> errors;

    public TradeValidationException(String message, List<ValidationError> errors) {
        super(message);
        this.errors = errors;
    }
}
