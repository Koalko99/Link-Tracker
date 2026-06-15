package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.model.ProcessedLinkUpdate;
import backend.academy.linktracker.ai.properties.AiAgentKafkaProperties;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class ProcessedLinkUpdatePublisher {
    private final KafkaTemplate<String, ProcessedLinkUpdate> kafkaTemplate;
    private final AiAgentKafkaProperties properties;

    public ProcessedLinkUpdatePublisher(
            KafkaTemplate<String, ProcessedLinkUpdate> kafkaTemplate, AiAgentKafkaProperties properties) {
        this.kafkaTemplate = kafkaTemplate;
        this.properties = properties;
    }

    public void publish(ProcessedLinkUpdate update) {
        kafkaTemplate
                .send(properties.getProcessedUpdatesTopic(), update.url(), update)
                .join();
    }
}
