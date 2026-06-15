package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.properties.StackoverflowProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class StackOverflowClient {
    private static final String CLIENT_NAME = "stackoverflow";

    private final WebClient client;
    private final HttpResilience resilience;
    private final String key;
    private final String accessToken;

    public StackOverflowClient(StackoverflowProperties properties, HttpResilience resilience) {
        this.client = WebClient.builder().baseUrl(properties.getApiUrl()).build();
        this.resilience = resilience;
        this.key = properties.getKey();
        this.accessToken = properties.getAccessToken();
    }

    public String fetchLastUpdated(String questionId) {
        StackOverflowQuestionsResponse response = resilience.execute(CLIENT_NAME, () -> client.get()
                .uri(uriBuilder -> {
                    var builder = uriBuilder
                            .path("/questions/{id}")
                            .queryParam("site", "stackoverflow")
                            .queryParam("filter", "default");
                    if (key != null && !key.isBlank()) {
                        builder.queryParam("key", key);
                    }
                    if (accessToken != null && !accessToken.isBlank()) {
                        builder.queryParam("access_token", accessToken);
                    }
                    return builder.build(questionId);
                })
                .retrieve()
                .bodyToMono(StackOverflowQuestionsResponse.class)
                .timeout(resilience.timeout())
                .block());

        if (response == null || response.items() == null || response.items().isEmpty()) {
            return "";
        }
        return Long.toString(response.items().getFirst().lastActivityDate());
    }

    public StackOverflowQuestionResponse fetchQuestion(String questionId) {
        StackOverflowQuestionsResponse response = resilience.execute(CLIENT_NAME, () -> client.get()
                .uri(uriBuilder -> addAuth(uriBuilder.path("/questions/{id}").queryParam("site", "stackoverflow"))
                        .build(questionId))
                .retrieve()
                .bodyToMono(StackOverflowQuestionsResponse.class)
                .timeout(resilience.timeout())
                .block());
        if (response == null || response.items() == null || response.items().isEmpty()) {
            return null;
        }
        return response.items().getFirst();
    }

    public List<StackOverflowAnswerResponse> fetchAnswers(String questionId) {
        StackOverflowAnswersResponse response = resilience.execute(CLIENT_NAME, () -> client.get()
                .uri(uriBuilder -> addAuth(uriBuilder
                                .path("/questions/{id}/answers")
                                .queryParam("site", "stackoverflow")
                                .queryParam("order", "desc")
                                .queryParam("sort", "creation")
                                .queryParam("pagesize", 100)
                                .queryParam("filter", "withbody"))
                        .build(questionId))
                .retrieve()
                .bodyToMono(StackOverflowAnswersResponse.class)
                .timeout(resilience.timeout())
                .block());
        return response == null || response.items() == null ? List.of() : response.items();
    }

    public List<StackOverflowCommentResponse> fetchComments(String questionId) {
        StackOverflowCommentsResponse response = resilience.execute(CLIENT_NAME, () -> client.get()
                .uri(uriBuilder -> addAuth(uriBuilder
                                .path("/questions/{id}/comments")
                                .queryParam("site", "stackoverflow")
                                .queryParam("order", "desc")
                                .queryParam("sort", "creation")
                                .queryParam("pagesize", 100)
                                .queryParam("filter", "withbody"))
                        .build(questionId))
                .retrieve()
                .bodyToMono(StackOverflowCommentsResponse.class)
                .timeout(resilience.timeout())
                .block());
        return response == null || response.items() == null ? List.of() : response.items();
    }

    private org.springframework.web.util.UriBuilder addAuth(org.springframework.web.util.UriBuilder builder) {
        if (key != null && !key.isBlank()) {
            builder.queryParam("key", key);
        }
        if (accessToken != null && !accessToken.isBlank()) {
            builder.queryParam("access_token", accessToken);
        }
        return builder;
    }

    public record StackOverflowQuestionsResponse(List<StackOverflowQuestionResponse> items) {}

    public record StackOverflowQuestionResponse(
            String title,
            @JsonProperty("last_activity_date") long lastActivityDate) {}

    public record StackOverflowAnswersResponse(List<StackOverflowAnswerResponse> items) {}

    public record StackOverflowAnswerResponse(
            Owner owner,
            @JsonProperty("creation_date") long creationDate,
            @JsonProperty("body") String body) {}

    public record StackOverflowCommentsResponse(List<StackOverflowCommentResponse> items) {}

    public record StackOverflowCommentResponse(
            Owner owner,
            @JsonProperty("creation_date") long creationDate,
            @JsonProperty("body") String body) {}

    public record Owner(@JsonProperty("display_name") String displayName) {}
}
