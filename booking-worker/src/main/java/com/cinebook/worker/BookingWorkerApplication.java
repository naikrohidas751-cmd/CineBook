package com.cinebook.worker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.amqp.core.Queue;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;

@SpringBootApplication
@EnableRabbit
public class BookingWorkerApplication {
    public static void main(String[] args) {
        SpringApplication.run(BookingWorkerApplication.class, args);
    }

    @Configuration
    static class BookingQueueConfiguration {
        @Bean
        Queue bookingCreatedQueue(@Value("${cinebook.booking.queue:cinebook.booking.created}") String queueName) {
            return new Queue(queueName, true);
        }
    }
}
