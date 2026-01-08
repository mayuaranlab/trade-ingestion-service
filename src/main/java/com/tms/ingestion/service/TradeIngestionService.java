package com.tms.ingestion.service;

import com.tms.common.config.kafka.KafkaTopics;
import com.tms.common.observability.logging.CorrelationIdFilter;
import com.tms.common.observability.metrics.TradeMetrics;
import com.tms.ingestion.dto.TradeRequest;
import com.tms.ingestion.dto.TradeResponse;
import com.tms.ingestion.entity.Trade;
import com.tms.ingestion.exception.TradeValidationException;
import com.tms.ingestion.repository.TradeRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Service for ingesting and processing trades from OMS.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class TradeIngestionService {

    private final TradeRepository tradeRepository;
    private final TradeValidationService validationService;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final TradeMetrics tradeMetrics;

    /**
     * Process an incoming trade from OMS.
     */
    @Transactional
    @CircuitBreaker(name = "database", fallbackMethod = "processTradeWithFallback")
    public TradeResponse processTrade(TradeRequest request) {
        String correlationId = CorrelationIdFilter.getCurrentCorrelationId();
        long startTime = System.currentTimeMillis();

        log.info("Processing trade: externalTradeId={}, correlationId={}",
            request.getExternalTradeId(), correlationId);

        tradeMetrics.incrementTradesReceived();

        try {
            // Check for duplicate trade
            if (tradeRepository.existsByExternalTradeId(request.getExternalTradeId())) {
                log.warn("Duplicate trade detected: externalTradeId={}", request.getExternalTradeId());
                throw new IllegalArgumentException("Trade already exists: " + request.getExternalTradeId());
            }

            // Validate trade
            validationService.validate(request);

            // Create trade entity
            Trade trade = createTradeEntity(request);

            // Save to database
            trade = tradeRepository.save(trade);
            log.info("Trade saved to database: tradeId={}, externalTradeId={}",
                trade.getTradeId(), trade.getExternalTradeId());

            // Update status to VALIDATED
            trade.setStatus(Trade.TradeStatus.VALIDATED);
            trade = tradeRepository.save(trade);

            // Publish to Kafka
            publishTradeValidatedEvent(trade, correlationId);

            tradeMetrics.incrementTradesValidated();

            long duration = System.currentTimeMillis() - startTime;
            tradeMetrics.recordTradeProcessingTime(duration);
            log.info("Trade processed successfully: tradeId={}, duration={}ms",
                trade.getTradeId(), duration);

            return mapToResponse(trade);

        } catch (TradeValidationException e) {
            tradeMetrics.incrementTradesRejected("validation_failed");
            publishTradeRejectedEvent(request, e, correlationId);
            throw e;
        } catch (Exception e) {
            log.error("Error processing trade: externalTradeId={}", request.getExternalTradeId(), e);
            tradeMetrics.incrementTradesRejected("processing_error");
            throw e;
        }
    }

    /**
     * Fallback method when circuit breaker is open.
     */
    public TradeResponse processTradeWithFallback(TradeRequest request, Exception e) {
        log.error("Circuit breaker open - trade processing failed: externalTradeId={}",
            request.getExternalTradeId(), e);
        throw new RuntimeException("Trade processing temporarily unavailable", e);
    }

    private Trade createTradeEntity(TradeRequest request) {
        BigDecimal grossAmount = request.getQuantity().multiply(request.getPrice());

        return Trade.builder()
            .externalTradeId(request.getExternalTradeId())
            .orderId(request.getOrderId())
            .accountCode(request.getAccountCode())
            .symbol(request.getSymbol())
            .counterpartyCode(request.getCounterpartyCode())
            .tradeType(Trade.TradeType.valueOf(request.getTradeType()))
            .side(Trade.Side.valueOf(request.getSide()))
            .quantity(request.getQuantity())
            .price(request.getPrice())
            .grossAmount(grossAmount)
            .netAmount(grossAmount) // Will be updated by enrichment service
            .currency(request.getCurrency().toUpperCase())
            .tradeDate(request.getTradeDate())
            .settlementDate(request.getSettlementDate())
            .status(Trade.TradeStatus.RECEIVED)
            .createdBy("SYSTEM")
            .build();
    }

    private void publishTradeValidatedEvent(Trade trade, String correlationId) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventId", UUID.randomUUID().toString());
        event.put("eventType", "TradeValidated");
        event.put("eventTime", Instant.now().toEpochMilli());
        event.put("correlationId", correlationId);
        event.put("source", "trade-ingestion-service");
        event.put("tradeId", trade.getTradeId().toString());
        event.put("externalTradeId", trade.getExternalTradeId());
        event.put("orderId", trade.getOrderId());
        event.put("accountCode", trade.getAccountCode());
        event.put("symbol", trade.getSymbol());
        event.put("counterpartyCode", trade.getCounterpartyCode());
        event.put("tradeType", trade.getTradeType().name());
        event.put("side", trade.getSide().name());
        event.put("quantity", trade.getQuantity().toString());
        event.put("price", trade.getPrice().toString());
        event.put("grossAmount", trade.getGrossAmount().toString());
        event.put("currency", trade.getCurrency());
        event.put("tradeDate", trade.getTradeDate().toString());
        event.put("settlementDate", trade.getSettlementDate().toString());
        event.put("status", trade.getStatus().name());

        kafkaTemplate.send(KafkaTopics.TRADES_VALIDATED, trade.getExternalTradeId(), event)
            .whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Failed to publish TradeValidated event: tradeId={}",
                        trade.getTradeId(), ex);
                } else {
                    log.debug("TradeValidated event published: tradeId={}, offset={}",
                        trade.getTradeId(), result.getRecordMetadata().offset());
                }
            });
    }

    private void publishTradeRejectedEvent(TradeRequest request, TradeValidationException e,
                                           String correlationId) {
        Map<String, Object> event = new HashMap<>();
        event.put("eventId", UUID.randomUUID().toString());
        event.put("eventType", "TradeRejected");
        event.put("eventTime", Instant.now().toEpochMilli());
        event.put("correlationId", correlationId);
        event.put("source", "trade-ingestion-service");
        event.put("externalTradeId", request.getExternalTradeId());
        event.put("orderId", request.getOrderId());
        event.put("rejectionReason", e.getMessage());
        event.put("validationErrors", e.getErrors());

        kafkaTemplate.send(KafkaTopics.TRADES_REJECTED, request.getExternalTradeId(), event)
            .whenComplete((result, ex) -> {
                if (ex != null) {
                    log.error("Failed to publish TradeRejected event: externalTradeId={}",
                        request.getExternalTradeId(), ex);
                } else {
                    log.debug("TradeRejected event published: externalTradeId={}",
                        request.getExternalTradeId());
                }
            });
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
