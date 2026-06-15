package backend.academy.linktracker.scrapper.poller;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.client.HttpResilience;
import backend.academy.linktracker.scrapper.client.StackOverflowClient;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.properties.HttpClientResilienceProperties;
import backend.academy.linktracker.scrapper.properties.StackoverflowProperties;
import com.github.tomakehurst.wiremock.WireMockServer;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class StackOverflowPollerServiceTest {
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
    void returnsNewAnswerWithRequiredFields() {
        wireMock.stubFor(get(urlPathEqualTo("/questions/123"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"items":[{"title":"How to test scrapper?","last_activity_date":1781010000}]}
                                """)));
        wireMock.stubFor(get(urlPathEqualTo("/questions/123/answers"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {
                                  "items": [
                                    {
                                      "owner": {"display_name": "Jon"},
                                      "creation_date": 1781013600,
                                      "body": "<p>Use WireMock and assert the produced event.</p>"
                                    }
                                  ]
                                }
                                """)));
        wireMock.stubFor(get(urlPathEqualTo("/questions/123/comments"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"items\":[]}")));
        StackOverflowPollerService service =
                new StackOverflowPollerService(new StackOverflowClient(properties(), resilience()));

        PollingResult result = service.poll(new Link(
                1L,
                "https://stackoverflow.com/questions/123/how-to-test-scrapper",
                List.of(),
                List.of(),
                "2026-06-09T12:00:00Z"));

        assertThat(result.updates()).singleElement().satisfies(event -> {
            assertThat(event.source()).isEqualTo(UpdateSource.STACK_OVERFLOW);
            assertThat(event.type()).isEqualTo("Answer");
            assertThat(event.title()).isEqualTo("How to test scrapper?");
            assertThat(event.username()).isEqualTo("Jon");
            assertThat(event.preview()).isEqualTo("Use WireMock and assert the produced event.");
        });
    }

    private StackoverflowProperties properties() {
        StackoverflowProperties properties = new StackoverflowProperties();
        properties.setApiUrl(wireMock.baseUrl());
        return properties;
    }

    private static HttpResilience resilience() {
        return new HttpResilience(new HttpClientResilienceProperties());
    }
}
