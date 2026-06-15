package backend.academy.linktracker.bot.properties;

import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.kafka")
public class KafkaNotificationProperties {
    private String processedUpdatesTopic = "link.processed-updates";
    private String dlqTopic = "link.processed-updates-dlq";
    private long retryAttempts = 3;
    private Duration retryBackoff = Duration.ofMillis(500);
}
