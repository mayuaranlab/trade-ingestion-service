package com.tms.ingestion.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * DTO for trade responses.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TradeResponse {

    private Long tradeId;
    private String externalTradeId;
    private String orderId;
    private String accountCode;
    private String symbol;
    private String counterpartyCode;
    private String tradeType;
    private String side;
    private BigDecimal quantity;
    private BigDecimal price;
    private BigDecimal grossAmount;
    private BigDecimal netAmount;
    private String currency;
    private LocalDate tradeDate;
    private LocalDate settlementDate;
    private String status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
