package com.example.demo;

import org.springframework.amqp.core.Queue;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

@Configuration
@ConditionalOnProperty(name = "cinebook.events.enabled", havingValue = "true", matchIfMissing = true)
public class BookingMessagingConfiguration {
    public static final String BOOKING_CREATED_QUEUE = "cinebook.booking.created";

    @Bean
    public Queue bookingCreatedQueue() {
        return new Queue(BOOKING_CREATED_QUEUE, true);
    }
}
