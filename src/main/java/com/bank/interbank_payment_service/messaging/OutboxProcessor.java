package com.bank.interbank_payment_service.messaging;

import com.bank.interbank_payment_service.domain.OutboxEvent;
import com.bank.interbank_payment_service.repository.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class OutboxProcessor {

    private static final Logger log = LoggerFactory.getLogger(OutboxProcessor.class);

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaTemplate<String, String> kafkaTemplate;

    public OutboxProcessor(OutboxEventRepository outboxEventRepository, 
                           KafkaTemplate<String, String> kafkaTemplate) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Scheduled(fixedDelayString = "1000")
    public void processOutbox() {
        List<OutboxEvent> events = outboxEventRepository.findAll();
        for (OutboxEvent event : events) {
            try {
                log.info("Publishing event for transfer: {}", event.getKey());
                // Send to Kafka synchronously to ensure delivery before DB update
                kafkaTemplate.send(event.getTopic(), event.getKey(), event.getPayload()).get();

                // If successful, remove from outbox table
                outboxEventRepository.delete(event);
            } catch (Exception e) {
                log.error("Failed to publish outbox event for key: {}", event.getKey(), e);
            }
        }
    }
}
