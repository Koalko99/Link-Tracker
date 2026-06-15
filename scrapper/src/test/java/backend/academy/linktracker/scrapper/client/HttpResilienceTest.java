package backend.academy.linktracker.scrapper.client;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import backend.academy.linktracker.scrapper.properties.GithubProperties;
import backend.academy.linktracker.scrapper.properties.HttpClientResilienceProperties;
import com.github.tomakehurst.wiremock.WireMockServer;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.time.Duration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HttpResilienceTest {
    private WireMockServer wireMock;

    @BeforeEach
    void setUp() {
        wireMock = new WireMockServer(0);
        wireMock.start();
    }

    @AfterEach
    void tearDown() {
        wireMock.stop();
    }

    @Test
    void timesOutBeforeSlowExternalServiceResponds() {
        wireMock.stubFor(get(urlPathEqualTo("/repos/acme/app"))
                .willReturn(aResponse()
                        .withFixedDelay(1_000)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"pushed_at\":\"2026-06-09T13:00:00Z\"}")));
        GitHubClient client =
                new GitHubClient(githubProperties(), resilience(1, Duration.ofMillis(1), Duration.ofMillis(100)));

        long startedAt = System.nanoTime();

        assertThatThrownBy(() -> client.fetchLastUpdated("acme", "app")).isInstanceOf(RuntimeException.class);
        assertThat(Duration.ofNanos(System.nanoTime() - startedAt)).isLessThan(Duration.ofMillis(900));
    }

    @Test
    void retriesRetryableStatusAndReturnsSuccessfulResponse() {
        wireMock.stubFor(get(urlPathEqualTo("/repos/acme/app"))
                .inScenario("retry")
                .whenScenarioStateIs("Started")
                .willReturn(aResponse().withStatus(500))
                .willSetStateTo("second"));
        wireMock.stubFor(get(urlPathEqualTo("/repos/acme/app"))
                .inScenario("retry")
                .whenScenarioStateIs("second")
                .willReturn(aResponse().withStatus(500))
                .willSetStateTo("third"));
        wireMock.stubFor(get(urlPathEqualTo("/repos/acme/app"))
                .inScenario("retry")
                .whenScenarioStateIs("third")
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"pushed_at\":\"2026-06-09T13:00:00Z\"}")));
        GitHubClient client =
                new GitHubClient(githubProperties(), resilience(3, Duration.ofMillis(100), Duration.ofSeconds(1)));

        String result = client.fetchLastUpdated("acme", "app");

        assertThat(result).isEqualTo("2026-06-09T13:00:00Z");
        wireMock.verify(3, getRequestedFor(urlPathEqualTo("/repos/acme/app")));
    }

    @Test
    void doesNotRetryNonRetryableStatus() {
        wireMock.stubFor(
                get(urlPathEqualTo("/repos/acme/app")).willReturn(aResponse().withStatus(400)));
        GitHubClient client =
                new GitHubClient(githubProperties(), resilience(3, Duration.ofMillis(1), Duration.ofSeconds(1)));

        assertThatThrownBy(() -> client.fetchLastUpdated("acme", "app")).isInstanceOf(RuntimeException.class);
        wireMock.verify(1, getRequestedFor(urlPathEqualTo("/repos/acme/app")));
    }

    @Test
    void usesConstantRetryBackoff() {
        wireMock.stubFor(
                get(urlPathEqualTo("/repos/acme/app")).willReturn(aResponse().withStatus(500)));
        GitHubClient client =
                new GitHubClient(githubProperties(), resilience(3, Duration.ofMillis(150), Duration.ofSeconds(1)));

        long startedAt = System.nanoTime();

        assertThatThrownBy(() -> client.fetchLastUpdated("acme", "app")).isInstanceOf(RuntimeException.class);
        assertThat(Duration.ofNanos(System.nanoTime() - startedAt)).isGreaterThanOrEqualTo(Duration.ofMillis(300));
        wireMock.verify(3, getRequestedFor(urlPathEqualTo("/repos/acme/app")));
    }

    @Test
    void opensCircuitBreakerAndSkipsExternalCall() {
        wireMock.stubFor(
                get(urlPathEqualTo("/repos/acme/app")).willReturn(aResponse().withStatus(500)));
        HttpResilience resilience = circuitBreakerResilience(Duration.ofSeconds(5));
        GitHubClient client = new GitHubClient(githubProperties(), resilience);

        assertThatThrownBy(() -> client.fetchLastUpdated("acme", "app")).isInstanceOf(RuntimeException.class);
        assertThatThrownBy(() -> client.fetchLastUpdated("acme", "app")).isInstanceOf(RuntimeException.class);

        assertThat(resilience.state("github")).isEqualTo(CircuitBreaker.State.OPEN);
        assertThatThrownBy(() -> client.fetchLastUpdated("acme", "app")).isInstanceOf(CallNotPermittedException.class);
        wireMock.verify(2, getRequestedFor(urlPathEqualTo("/repos/acme/app")));
    }

    @Test
    void closesCircuitBreakerAfterSuccessfulHalfOpenProbeCalls() throws InterruptedException {
        wireMock.stubFor(
                get(urlPathEqualTo("/repos/acme/app")).willReturn(aResponse().withStatus(500)));
        HttpResilience resilience = circuitBreakerResilience(Duration.ofMillis(100));
        GitHubClient client = new GitHubClient(githubProperties(), resilience);

        assertThatThrownBy(() -> client.fetchLastUpdated("acme", "app")).isInstanceOf(RuntimeException.class);
        assertThatThrownBy(() -> client.fetchLastUpdated("acme", "app")).isInstanceOf(RuntimeException.class);
        Thread.sleep(150);
        wireMock.resetAll();
        wireMock.stubFor(get(urlPathEqualTo("/repos/acme/app"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"pushed_at\":\"2026-06-09T13:00:00Z\"}")));

        client.fetchLastUpdated("acme", "app");
        client.fetchLastUpdated("acme", "app");

        assertThat(resilience.state("github")).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    @Test
    void reopensCircuitBreakerAfterFailedHalfOpenProbeCalls() throws InterruptedException {
        wireMock.stubFor(
                get(urlPathEqualTo("/repos/acme/app")).willReturn(aResponse().withStatus(500)));
        HttpResilience resilience = circuitBreakerResilience(Duration.ofMillis(100));
        GitHubClient client = new GitHubClient(githubProperties(), resilience);

        assertThatThrownBy(() -> client.fetchLastUpdated("acme", "app")).isInstanceOf(RuntimeException.class);
        assertThatThrownBy(() -> client.fetchLastUpdated("acme", "app")).isInstanceOf(RuntimeException.class);
        Thread.sleep(150);
        assertThatThrownBy(() -> client.fetchLastUpdated("acme", "app")).isInstanceOf(RuntimeException.class);
        assertThatThrownBy(() -> client.fetchLastUpdated("acme", "app")).isInstanceOf(RuntimeException.class);

        assertThat(resilience.state("github")).isEqualTo(CircuitBreaker.State.OPEN);
    }

    private GithubProperties githubProperties() {
        GithubProperties properties = new GithubProperties();
        properties.setApiUrl(wireMock.baseUrl());
        return properties;
    }

    private static HttpResilience resilience(int maxAttempts, Duration backoff, Duration timeout) {
        HttpClientResilienceProperties properties = new HttpClientResilienceProperties();
        properties.setTimeout(timeout);
        properties.getRetry().setMaxAttempts(maxAttempts);
        properties.getRetry().setBackoff(backoff);
        properties.getCircuitBreaker().setMinimumNumberOfCalls(10);
        properties.getCircuitBreaker().setSlidingWindowSize(10);
        return new HttpResilience(properties);
    }

    private static HttpResilience circuitBreakerResilience(Duration waitDuration) {
        HttpClientResilienceProperties properties = new HttpClientResilienceProperties();
        properties.setTimeout(Duration.ofSeconds(1));
        properties.getRetry().setMaxAttempts(1);
        properties.getCircuitBreaker().setMinimumNumberOfCalls(2);
        properties.getCircuitBreaker().setSlidingWindowSize(2);
        properties.getCircuitBreaker().setFailureRateThreshold(50);
        properties.getCircuitBreaker().setPermittedCallsInHalfOpenState(2);
        properties.getCircuitBreaker().setWaitDurationInOpenState(waitDuration);
        return new HttpResilience(properties);
    }
}
