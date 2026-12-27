package com.cinebook.service;

import com.cinebook.*;
import com.cinebook.repository.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class BookingEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(BookingEventPublisher.class);
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;
    private final boolean eventsEnabled;

    public BookingEventPublisher(RabbitTemplate rabbitTemplate, ObjectMapper objectMapper,
                                 @Value("${cinebook.events.enabled:true}") boolean eventsEnabled) {
        this.rabbitTemplate = rabbitTemplate;
        this.objectMapper = objectMapper;
        this.eventsEnabled = eventsEnabled;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void publishBookingCreated(BookingCreatedEvent event) {
        if (!eventsEnabled) return;
        try {
            String payload = objectMapper.writeValueAsString(event);
            rabbitTemplate.convertAndSend("", BookingMessagingConfiguration.BOOKING_CREATED_QUEUE, payload);
        } catch (Exception error) {
            log.warn("Booking {} was saved, but its RabbitMQ event could not be published.",
                    event.confirmationCode(), error);
        }
    }
}
