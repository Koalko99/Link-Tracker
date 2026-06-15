package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.model.IncomingLinkUpdate;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class RawLinkUpdateListener {
    private final ObjectMapper objectMapper;
    private final LinkUpdateProcessor processor;
    private final LinkUpdateGroupingService groupingService;

    public RawLinkUpdateListener(
            ObjectMapper objectMapper, LinkUpdateProcessor processor, LinkUpdateGroupingService groupingService) {
        this.objectMapper = objectMapper;
        this.processor = processor;
        this.groupingService = groupingService;
    }

    @KafkaListener(topics = "${app.kafka.raw-updates-topic:link.raw-updates}")
    public void receive(@Payload String payload) {
        try {
            IncomingLinkUpdate update = objectMapper.readValue(payload, IncomingLinkUpdate.class);
            processor.process(update).ifPresent(groupingService::accept);
        } catch (JsonProcessingException e) {
            log.warn("raw_link_update_deserialization_failed payload={}", payload, e);
        }
    }
}
