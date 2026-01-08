package com.tms.ingestion.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * DTO for incoming trade requests from OMS.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TradeRequest {

    @NotBlank(message = "External trade ID is required")
    @Size(max = 50, message = "External trade ID must not exceed 50 characters")
    private String externalTradeId;

    @NotBlank(message = "Order ID is required")
    @Size(max = 50, message = "Order ID must not exceed 50 characters")
    private String orderId;

    @NotBlank(message = "Account code is required")
    @Size(max = 50, message = "Account code must not exceed 50 characters")
    private String accountCode;

    @NotBlank(message = "Symbol is required")
    @Size(max = 20, message = "Symbol must not exceed 20 characters")
    private String symbol;

    @NotBlank(message = "Counterparty code is required")
    @Size(max = 50, message = "Counterparty code must not exceed 50 characters")
    private String counterpartyCode;

    @NotBlank(message = "Trade type is required")
    @Pattern(regexp = "NEW|AMEND|CANCEL", message = "Trade type must be NEW, AMEND, or CANCEL")
    private String tradeType;

    @NotBlank(message = "Side is required")
    @Pattern(regexp = "BUY|SELL", message = "Side must be BUY or SELL")
    private String side;

    @NotNull(message = "Quantity is required")
    @DecimalMin(value = "0.00000001", message = "Quantity must be greater than 0")
    @Digits(integer = 18, fraction = 8, message = "Quantity format is invalid")
    private BigDecimal quantity;

    @NotNull(message = "Price is required")
    @DecimalMin(value = "0.00000001", message = "Price must be greater than 0")
    @Digits(integer = 18, fraction = 8, message = "Price format is invalid")
    private BigDecimal price;

    @NotBlank(message = "Currency is required")
    @Size(min = 3, max = 3, message = "Currency must be a 3-character ISO code")
    private String currency;

    @NotNull(message = "Trade date is required")
    private LocalDate tradeDate;

    @NotNull(message = "Settlement date is required")
    private LocalDate settlementDate;
}
