package org.daivu.blogsystem.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.ObjectMapper;

@Component
@RequiredArgsConstructor
@Slf4j
public class PostEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    @Value("${app.kafka.topics.post-liked}")
    private String postLikedTopic;

    public void publishPostLiked(PostLikedEvent event) {
        String payload = objectMapper.writeValueAsString(event);
        Runnable send = () -> send(postLikedTopic, String.valueOf(event.postId()), payload);

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send.run();
                }
            });
        } else {
            send.run();
        }
    }

    private void send(String topic, String key, String payload) {
        try {
            kafkaTemplate.send(topic, key, payload).whenComplete((result, error) -> {
                if (error != null) {
                    log.error("Failed to publish event to topic '{}' (key={}): {}", topic, key, error.toString());
                }
            });
        } catch (RuntimeException ex) {
            log.error("Failed to publish event to topic '{}' (key={}): {}", topic, key, ex.toString());
        }
    }
}
