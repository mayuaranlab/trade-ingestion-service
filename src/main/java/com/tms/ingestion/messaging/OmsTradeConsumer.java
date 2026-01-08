package com.tms.ingestion.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tms.common.config.kafka.KafkaTopics;
import com.tms.common.observability.logging.CorrelationIdFilter;
import com.tms.ingestion.dto.TradeRequest;
import com.tms.ingestion.service.TradeIngestionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.UUID;

/**
 * Kafka consumer for trades from OMS.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class OmsTradeConsumer {

    private final TradeIngestionService tradeIngestionService;
    private final ObjectMapper objectMapper;

    @KafkaListener(
        topics = KafkaTopics.OMS_TRADES_RAW,
        groupId = "${spring.kafka.consumer.group-id}",
        containerFactory = "kafkaListenerContainerFactory"
    )
    public void consumeTrade(ConsumerRecord<String, Object> record, Acknowledgment acknowledgment) {
        String correlationId = extractCorrelationId(record);
        CorrelationIdFilter.setCorrelationId(correlationId);

        try {
            log.info("Received trade from OMS: key={}, partition={}, offset={}",
                record.key(), record.partition(), record.offset());

            TradeRequest request = parseTradeRequest(record.value());

            if (request != null) {
                tradeIngestionService.processTrade(request);
                acknowledgment.acknowledge();
                log.debug("Trade processed and acknowledged: externalTradeId={}",
                    request.getExternalTradeId());
            } else {
                log.error("Failed to parse trade request from record: key={}", record.key());
                // Still acknowledge to avoid reprocessing - message will be in DLQ
                acknowledgment.acknowledge();
            }

        } catch (Exception e) {
            log.error("Error processing trade from OMS: key={}", record.key(), e);
            // Don't acknowledge - let retry logic handle it
            // After retries exhausted, message goes to DLQ
            throw e;
        } finally {
            CorrelationIdFilter.clearCorrelationId();
        }
    }

    private String extractCorrelationId(ConsumerRecord<String, Object> record) {
        // Try to extract correlation ID from headers
        if (record.headers() != null) {
            var header = record.headers().lastHeader("correlationId");
            if (header != null) {
                return new String(header.value());
            }
        }
        // Generate new correlation ID if not present
        return UUID.randomUUID().toString();
    }

    @SuppressWarnings("unchecked")
    private TradeRequest parseTradeRequest(Object value) {
        try {
            if (value instanceof Map) {
                return objectMapper.convertValue(value, TradeRequest.class);
            } else if (value instanceof String) {
                return objectMapper.readValue((String) value, TradeRequest.class);
            } else {
                log.warn("Unexpected message type: {}", value.getClass().getName());
                return null;
            }
        } catch (Exception e) {
            log.error("Failed to parse trade request", e);
            return null;
        }
    }
}
