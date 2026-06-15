package backend.academy.linktracker.scrapper.properties;

import java.time.Duration;
import java.util.Set;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.http-client")
@Validated
@Getter
@Setter
@EqualsAndHashCode
@NoArgsConstructor
public class HttpClientResilienceProperties {

    private Duration timeout = Duration.ofSeconds(2);

    private Retry retry = new Retry();

    private CircuitBreaker circuitBreaker = new CircuitBreaker();

    @Getter
    @Setter
    @EqualsAndHashCode
    @NoArgsConstructor
    public static class Retry {
        private int maxAttempts = 3;
        private Duration backoff = Duration.ofMillis(500);
        private Set<Integer> retryableStatuses = Set.of(500, 502, 503, 504);
    }

    @Getter
    @Setter
    @EqualsAndHashCode
    @NoArgsConstructor
    public static class CircuitBreaker {
        private int slidingWindowSize = 10;
        private int minimumNumberOfCalls = 5;
        private float failureRateThreshold = 100;
        private int permittedCallsInHalfOpenState = 5;
        private Duration waitDurationInOpenState = Duration.ofSeconds(1);
    }
}
