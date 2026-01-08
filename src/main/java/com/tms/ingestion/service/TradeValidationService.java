package com.tms.ingestion.service;

import com.tms.ingestion.dto.TradeRequest;
import com.tms.ingestion.exception.TradeValidationException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Service for validating incoming trades.
 */
@Service
@Slf4j
public class TradeValidationService {

    private static final Set<String> VALID_CURRENCIES = Set.of(
        "USD", "EUR", "GBP", "JPY", "CHF", "AUD", "CAD", "HKD", "SGD", "CNY"
    );

    /**
     * Validates a trade request and returns a list of validation errors.
     * Throws TradeValidationException if validation fails.
     */
    public void validate(TradeRequest request) {
        List<ValidationError> errors = new ArrayList<>();

        // Validate trade date is not in the future
        if (request.getTradeDate() != null && request.getTradeDate().isAfter(LocalDate.now())) {
            errors.add(new ValidationError("tradeDate", "Trade date cannot be in the future", "TRD-VAL-001"));
        }

        // Validate settlement date is >= trade date
        if (request.getTradeDate() != null && request.getSettlementDate() != null) {
            if (request.getSettlementDate().isBefore(request.getTradeDate())) {
                errors.add(new ValidationError("settlementDate",
                    "Settlement date must be on or after trade date", "TRD-VAL-002"));
            }
        }

        // Validate currency
        if (request.getCurrency() != null && !VALID_CURRENCIES.contains(request.getCurrency().toUpperCase())) {
            errors.add(new ValidationError("currency",
                "Invalid currency code: " + request.getCurrency(), "TRD-VAL-003"));
        }

        // Validate quantity is positive
        if (request.getQuantity() != null && request.getQuantity().signum() <= 0) {
            errors.add(new ValidationError("quantity",
                "Quantity must be greater than zero", "TRD-VAL-004"));
        }

        // Validate price is positive
        if (request.getPrice() != null && request.getPrice().signum() <= 0) {
            errors.add(new ValidationError("price",
                "Price must be greater than zero", "TRD-VAL-005"));
        }

        // If there are validation errors, throw exception
        if (!errors.isEmpty()) {
            log.warn("Trade validation failed for externalTradeId={}: {} errors found",
                request.getExternalTradeId(), errors.size());
            throw new TradeValidationException(
                "Trade validation failed with " + errors.size() + " error(s)",
                errors
            );
        }

        log.debug("Trade validation passed for externalTradeId={}", request.getExternalTradeId());
    }

    /**
     * Represents a single validation error.
     */
    public record ValidationError(String field, String message, String code) {}
}
