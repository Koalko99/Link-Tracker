package backend.academy.linktracker.scrapper.properties;

import java.time.Duration;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.rate-limiter")
@Validated
@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
public class RateLimiterProperties {

    private boolean enabled = true;

    private int limitForPeriod = 60;

    private Duration limitRefreshPeriod = Duration.ofMinutes(1);
}
