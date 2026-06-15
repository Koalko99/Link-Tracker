package backend.academy.linktracker.scrapper.poller;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.get;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.client.HttpResilience;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.properties.GithubProperties;
import backend.academy.linktracker.scrapper.properties.HttpClientResilienceProperties;
import com.github.tomakehurst.wiremock.WireMockServer;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GitHubPollerServiceTest {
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
    void returnsNewIssueWithRequiredFields() {
        wireMock.stubFor(get(urlPathEqualTo("/repos/acme/app/issues"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                [
                                  {
                                    "title": "Broken login",
                                    "user": {"login": "octocat"},
                                    "created_at": "2026-06-09T13:00:00Z",
                                    "body": "Login fails for valid users"
                                  }
                                ]
                                """)));
        wireMock.stubFor(get(urlPathEqualTo("/repos/acme/app/pulls"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("[]")));
        GitHubPollerService service = new GitHubPollerService(new GitHubClient(githubProperties(), resilience()));

        PollingResult result =
                service.poll(new Link(1L, "https://github.com/acme/app", List.of(), List.of(), "2026-06-09T12:00:00Z"));

        assertThat(result.lastUpdated()).isEqualTo("2026-06-09T13:00:00Z");
        assertThat(result.updates()).singleElement().satisfies(event -> {
            assertThat(event.source()).isEqualTo(UpdateSource.GITHUB);
            assertThat(event.type()).isEqualTo("Issue");
            assertThat(event.title()).isEqualTo("Broken login");
            assertThat(event.username()).isEqualTo("octocat");
            assertThat(event.preview()).isEqualTo("Login fails for valid users");
        });
    }

    private GithubProperties githubProperties() {
        GithubProperties properties = new GithubProperties();
        properties.setApiUrl(wireMock.baseUrl());
        return properties;
    }

    private static HttpResilience resilience() {
        return new HttpResilience(new HttpClientResilienceProperties());
    }
}
