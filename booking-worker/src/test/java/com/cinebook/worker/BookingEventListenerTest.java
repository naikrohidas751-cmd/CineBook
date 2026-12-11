package com.cinebook.worker;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.AmqpRejectAndDontRequeueException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BookingEventListenerTest {
    private final BookingEventListener listener = new BookingEventListener(new ObjectMapper());

    @Test
    void acceptsValidBookingEvent() {
        Message message = message("""
                {"eventType":"booking.created","confirmationCode":"ABC12345","movieTitle":"Sample",
                 "city":"Bengaluru","showDate":"2026-12-12","showTime":"7:30 PM","seats":["D4"],"total":250}
                """);

        assertDoesNotThrow(() -> listener.onBookingCreated(message));
    }

    @Test
    void rejectsMalformedEventWithoutRequeue() {
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> listener.onBookingCreated(message("{not-json")));
    }

    @Test
    void rejectsUnexpectedEventWithoutRequeue() {
        assertThrows(AmqpRejectAndDontRequeueException.class,
                () -> listener.onBookingCreated(message("""
                        {"eventType":"booking.cancelled","confirmationCode":"ABC12345"}
                        """)));
    }

    private static Message message(String body) {
        return new Message(body.getBytes(StandardCharsets.UTF_8), new MessageProperties());
    }
}
