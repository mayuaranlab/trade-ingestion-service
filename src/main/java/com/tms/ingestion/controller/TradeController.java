package com.tms.ingestion.controller;

import com.tms.ingestion.dto.TradeRequest;
import com.tms.ingestion.dto.TradeResponse;
import com.tms.ingestion.entity.Trade;
import com.tms.ingestion.exception.TradeValidationException;
import com.tms.ingestion.repository.TradeRepository;
import com.tms.ingestion.service.TradeIngestionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * REST controller for trade ingestion operations.
 */
@RestController
@RequestMapping("/api/v1/trades")
@RequiredArgsConstructor
@Slf4j
public class TradeController {

    private final TradeIngestionService tradeIngestionService;
    private final TradeRepository tradeRepository;

    /**
     * Submit a new trade for processing.
     */
    @PostMapping
    public ResponseEntity<TradeResponse> submitTrade(@Valid @RequestBody TradeRequest request) {
        log.info("Received trade submission: externalTradeId={}", request.getExternalTradeId());
        TradeResponse response = tradeIngestionService.processTrade(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Get trade by ID.
     */
    @GetMapping("/{tradeId}")
    public ResponseEntity<TradeResponse> getTradeById(@PathVariable Long tradeId) {
        return tradeRepository.findById(tradeId)
            .map(this::mapToResponse)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get trade by external trade ID.
     */
    @GetMapping("/external/{externalTradeId}")
    public ResponseEntity<TradeResponse> getTradeByExternalId(@PathVariable String externalTradeId) {
        return tradeRepository.findByExternalTradeId(externalTradeId)
            .map(this::mapToResponse)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
    }

    /**
     * List trades with optional filters.
     */
    @GetMapping
    public ResponseEntity<Page<TradeResponse>> listTrades(
            @RequestParam(required = false) LocalDate tradeDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {

        PageRequest pageRequest = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<Trade> trades;
        if (tradeDate != null) {
            trades = tradeRepository.findByTradeDate(tradeDate, pageRequest);
        } else {
            trades = tradeRepository.findAll(pageRequest);
        }

        Page<TradeResponse> response = trades.map(this::mapToResponse);
        return ResponseEntity.ok(response);
    }

    /**
     * Exception handler for validation errors.
     */
    @ExceptionHandler(TradeValidationException.class)
    public ResponseEntity<Map<String, Object>> handleValidationException(TradeValidationException e) {
        Map<String, Object> error = new HashMap<>();
        error.put("code", "TRD-422");
        error.put("message", e.getMessage());
        error.put("errors", e.getErrors());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(error);
    }

    /**
     * Exception handler for duplicate trades.
     */
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleDuplicateException(IllegalArgumentException e) {
        Map<String, Object> error = new HashMap<>();
        error.put("code", "TRD-409");
        error.put("message", e.getMessage());
        return ResponseEntity.status(HttpStatus.CONFLICT).body(error);
    }

    private TradeResponse mapToResponse(Trade trade) {
        return TradeResponse.builder()
            .tradeId(trade.getTradeId())
            .externalTradeId(trade.getExternalTradeId())
            .orderId(trade.getOrderId())
            .accountCode(trade.getAccountCode())
            .symbol(trade.getSymbol())
            .counterpartyCode(trade.getCounterpartyCode())
            .tradeType(trade.getTradeType().name())
            .side(trade.getSide().name())
            .quantity(trade.getQuantity())
            .price(trade.getPrice())
            .grossAmount(trade.getGrossAmount())
            .netAmount(trade.getNetAmount())
            .currency(trade.getCurrency())
            .tradeDate(trade.getTradeDate())
            .settlementDate(trade.getSettlementDate())
            .status(trade.getStatus().name())
            .createdAt(trade.getCreatedAt())
            .updatedAt(trade.getUpdatedAt())
            .build();
    }
}
