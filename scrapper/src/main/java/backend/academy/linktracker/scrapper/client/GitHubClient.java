package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.properties.GithubProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class GitHubClient {
    private final WebClient client;
    private final String token;

    public GitHubClient(GithubProperties properties) {
        this.client = WebClient.builder()
                .baseUrl("https://api.github.com")
                .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github+json")
                .defaultHeader(HttpHeaders.USER_AGENT, "link-tracker-scrapper")
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
        this.token = properties.getToken();
    }

    public String fetchLastUpdated(String owner, String repo) {
        WebClient.RequestHeadersSpec<?> request = client.get().uri("/repos/{owner}/{repo}", owner, repo);
        if (token != null && !token.isBlank()) {
            request = request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        GitHubRepositoryResponse response =
                request.retrieve().bodyToMono(GitHubRepositoryResponse.class).block();
        return response == null ? "" : response.pushedAt();
    }

    public record GitHubRepositoryResponse(
            @JsonProperty("pushed_at") String pushedAt) {}
}
