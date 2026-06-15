package backend.academy.linktracker.scrapper.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

@Component
public class BotHttpSender {
    private static final String CLIENT_NAME = "bot-http";

    private final WebClient webClient;
    private final HttpResilience resilience;

    public BotHttpSender(@Value("${app.bot-api-url:http://localhost:8080}") String baseUrl, HttpResilience resilience) {
        this.webClient = WebClient.builder().baseUrl(baseUrl).build();
        this.resilience = resilience;
    }

    public void send(LinkUpdate dto) {
        resilience.execute(CLIENT_NAME, () -> webClient
                .post()
                .uri("/updates")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(dto)
                .retrieve()
                .toBodilessEntity()
                .timeout(resilience.timeout())
                .block());
    }

    public Mono<Void> sendAsync(LinkUpdate dto) {
        return webClient
                .post()
                .uri("/updates")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(dto)
                .retrieve()
                .toBodilessEntity()
                .then();
    }
}
