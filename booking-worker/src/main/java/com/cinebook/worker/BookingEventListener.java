package com.cinebook.worker;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
public class BookingEventListener {
    private static final Logger log = LoggerFactory.getLogger(BookingEventListener.class);
    private final ObjectMapper objectMapper;

    public BookingEventListener(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @RabbitListener(queues = "${cinebook.booking.queue:cinebook.booking.created}")
    public void onBookingCreated(Message message) {
        JsonNode event;
        try {
            event = objectMapper.readTree(new String(message.getBody(), StandardCharsets.UTF_8));
        } catch (IOException error) {
            throw new AmqpRejectAndDontRequeueException("Invalid booking event JSON.", error);
        }
        if (!"booking.created".equals(event.path("eventType").asText())
                || event.path("confirmationCode").asText().isBlank()) {
            throw new AmqpRejectAndDontRequeueException("Unexpected booking event payload.");
        }

        log.info("Booking event received: type={}, movieTitle={}, city={}, showDate={}, showTime={}, seats={}, total={}",
                event.path("eventType").asText(),
                event.path("movieTitle").asText(),
                event.path("city").asText(),
                event.path("showDate").asText(),
                event.path("showTime").asText(),
                event.path("seats"),
                event.path("total").asText());
    }
}
