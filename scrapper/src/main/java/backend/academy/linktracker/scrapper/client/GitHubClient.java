package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.properties.GithubProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class GitHubClient {
    private static final String CLIENT_NAME = "github";

    private final WebClient client;
    private final HttpResilience resilience;
    private final String token;

    public GitHubClient(GithubProperties properties, HttpResilience resilience) {
        this.client = WebClient.builder()
                .baseUrl(properties.getApiUrl())
                .defaultHeader(HttpHeaders.ACCEPT, "application/vnd.github+json")
                .defaultHeader(HttpHeaders.USER_AGENT, "link-tracker-scrapper")
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
        this.resilience = resilience;
        this.token = properties.getToken();
    }

    public String fetchLastUpdated(String owner, String repo) {
        WebClient.RequestHeadersSpec<?> request = client.get().uri("/repos/{owner}/{repo}", owner, repo);
        if (token != null && !token.isBlank()) {
            request = request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        WebClient.RequestHeadersSpec<?> finalRequest = request;
        GitHubRepositoryResponse response = resilience.execute(CLIENT_NAME, () -> finalRequest
                .retrieve()
                .bodyToMono(GitHubRepositoryResponse.class)
                .timeout(resilience.timeout())
                .block());
        return response == null ? "" : response.pushedAt();
    }

    public List<GitHubIssueResponse> fetchIssues(String owner, String repo) {
        WebClient.RequestHeadersSpec<?> request = client.get().uri(uriBuilder -> uriBuilder
                .path("/repos/{owner}/{repo}/issues")
                .queryParam("state", "all")
                .queryParam("sort", "created")
                .queryParam("direction", "desc")
                .queryParam("per_page", 100)
                .build(owner, repo));
        return retrieveList(request, GitHubIssueResponse.class);
    }

    public List<GitHubPullRequestResponse> fetchPullRequests(String owner, String repo) {
        WebClient.RequestHeadersSpec<?> request = client.get().uri(uriBuilder -> uriBuilder
                .path("/repos/{owner}/{repo}/pulls")
                .queryParam("state", "all")
                .queryParam("sort", "created")
                .queryParam("direction", "desc")
                .queryParam("per_page", 100)
                .build(owner, repo));
        return retrieveList(request, GitHubPullRequestResponse.class);
    }

    private <T> List<T> retrieveList(WebClient.RequestHeadersSpec<?> request, Class<T> elementType) {
        if (token != null && !token.isBlank()) {
            request = request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        WebClient.RequestHeadersSpec<?> finalRequest = request;
        List<T> response = resilience.execute(CLIENT_NAME, () -> finalRequest
                .retrieve()
                .bodyToFlux(elementType)
                .collectList()
                .timeout(resilience.timeout())
                .block());
        return response == null ? List.of() : response;
    }

    public record GitHubRepositoryResponse(
            @JsonProperty("pushed_at") String pushedAt) {}

    public record GitHubIssueResponse(
            String title,
            GitHubUserResponse user,
            @JsonProperty("created_at") String createdAt,
            String body,
            @JsonProperty("pull_request") Map<String, Object> pullRequest) {}

    public record GitHubPullRequestResponse(
            String title,
            GitHubUserResponse user,
            @JsonProperty("created_at") String createdAt,
            String body) {}

    public record GitHubUserResponse(String login) {}
}
