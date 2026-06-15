package backend.academy.linktracker.ai.properties;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.kafka")
public class AiAgentKafkaProperties {
    private String rawUpdatesTopic = "link.raw-updates";
    private String processedUpdatesTopic = "link.processed-updates";
}
