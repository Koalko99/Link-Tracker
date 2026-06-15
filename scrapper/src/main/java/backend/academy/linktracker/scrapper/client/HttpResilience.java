package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.properties.HttpClientResilienceProperties;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

@Component
public class HttpResilience {

    private final HttpClientResilienceProperties properties;
    private final Map<String, Retry> retries = new ConcurrentHashMap<>();
    private final Map<String, CircuitBreaker> circuitBreakers = new ConcurrentHashMap<>();

    public HttpResilience(HttpClientResilienceProperties properties) {
        this.properties = properties;
    }

    public Duration timeout() {
        return properties.getTimeout();
    }

    public <T> T execute(String name, Supplier<T> supplier) {
        Supplier<T> retryingSupplier = Retry.decorateSupplier(retry(name), supplier);
        Supplier<T> protectedSupplier = CircuitBreaker.decorateSupplier(circuitBreaker(name), retryingSupplier);
        return protectedSupplier.get();
    }

    public CircuitBreaker.State state(String name) {
        return circuitBreaker(name).getState();
    }

    private Retry retry(String name) {
        return retries.computeIfAbsent(name, ignored -> Retry.of(name, retryConfig()));
    }

    private CircuitBreaker circuitBreaker(String name) {
        return circuitBreakers.computeIfAbsent(name, ignored -> CircuitBreaker.of(name, circuitBreakerConfig()));
    }

    private RetryConfig retryConfig() {
        HttpClientResilienceProperties.Retry retry = properties.getRetry();
        return RetryConfig.custom()
                .maxAttempts(retry.getMaxAttempts())
                .intervalFunction(IntervalFunction.of(retry.getBackoff()))
                .retryOnException(this::isRetryable)
                .build();
    }

    private CircuitBreakerConfig circuitBreakerConfig() {
        HttpClientResilienceProperties.CircuitBreaker circuitBreaker = properties.getCircuitBreaker();
        return CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(circuitBreaker.getSlidingWindowSize())
                .minimumNumberOfCalls(circuitBreaker.getMinimumNumberOfCalls())
                .failureRateThreshold(circuitBreaker.getFailureRateThreshold())
                .permittedNumberOfCallsInHalfOpenState(circuitBreaker.getPermittedCallsInHalfOpenState())
                .waitDurationInOpenState(circuitBreaker.getWaitDurationInOpenState())
                .build();
    }

    private boolean isRetryable(Throwable throwable) {
        Throwable cause = unwrap(throwable);
        if (cause instanceof WebClientResponseException responseException) {
            return properties
                    .getRetry()
                    .getRetryableStatuses()
                    .contains(responseException.getStatusCode().value());
        }
        return cause instanceof TimeoutException || cause instanceof WebClientRequestException;
    }

    private static Throwable unwrap(Throwable throwable) {
        Throwable current = throwable;
        while (current.getCause() != null) {
            if (current instanceof WebClientResponseException
                    || current instanceof TimeoutException
                    || current instanceof WebClientRequestException) {
                return current;
            }
            current = current.getCause();
        }
        return current;
    }
}
