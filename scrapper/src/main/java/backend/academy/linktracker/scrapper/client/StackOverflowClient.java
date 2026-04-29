package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.scrapper.properties.StackoverflowProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

@Component
public class StackOverflowClient {
    private final WebClient client;
    private final String key;
    private final String accessToken;

    public StackOverflowClient(StackoverflowProperties properties) {
        this.client =
                WebClient.builder().baseUrl("https://api.stackexchange.com/2.3").build();
        this.key = properties.getKey();
        this.accessToken = properties.getAccessToken();
    }

    public String fetchLastUpdated(String questionId) {
        StackOverflowQuestionsResponse response = client.get()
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
                .block();

        if (response == null || response.items() == null || response.items().isEmpty()) {
            return "";
        }
        return Long.toString(response.items().getFirst().lastActivityDate());
    }

    public record StackOverflowQuestionsResponse(List<StackOverflowQuestionResponse> items) {}

    public record StackOverflowQuestionResponse(
            @JsonProperty("last_activity_date") long lastActivityDate) {}
}
