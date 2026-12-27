package com.cinebook;

import com.cinebook.service.CatalogUpdateBroadcaster;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.messaging.converter.SimpleMessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "CINEBOOK_JWT_SECRET=dGVzdC1jaW5lYm9vay1qd3Qta2V5LWZvci1qdW5pdC10ZXN0cw==")
@ActiveProfiles("local")
class CatalogWebSocketIntegrationTest {
    @LocalServerPort
    private int port;
    @Autowired
    private CatalogUpdateBroadcaster broadcaster;

    @Test
    void publishesCatalogRefreshNotificationsToStompSubscribers() throws Exception {
        WebSocketStompClient client = new WebSocketStompClient(new StandardWebSocketClient());
        client.setMessageConverter(new SimpleMessageConverter());
        CountDownLatch received = new CountDownLatch(1);
        AtomicReference<String> update = new AtomicReference<>();

        try {
            StompSession session = client.connectAsync("ws://localhost:" + port + "/ws",
                    new StompSessionHandlerAdapter() { }).get(5, TimeUnit.SECONDS);
            session.subscribe(CatalogUpdateBroadcaster.TOPIC, new StompFrameHandler() {
                @Override
                public java.lang.reflect.Type getPayloadType(StompHeaders headers) {
                    return byte[].class;
                }

                @Override
                public void handleFrame(StompHeaders headers, Object payload) {
                    update.set(new String((byte[]) payload, StandardCharsets.UTF_8));
                    received.countDown();
                }
            });
            Thread.sleep(1000);
            Instant timestamp = Instant.now();
            broadcaster.publish(timestamp, 12);

            assertTrue(received.await(5, TimeUnit.SECONDS), "Expected a STOMP catalog update.");
            assertTrue(update.get().contains(timestamp.toString()));
            assertTrue(update.get().contains("\"movieCount\":12"));
            session.disconnect();
        } finally {
            client.stop();
        }
    }
}
