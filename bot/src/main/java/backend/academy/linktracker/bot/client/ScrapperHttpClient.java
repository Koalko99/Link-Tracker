package backend.academy.linktracker.bot.client;

import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

@Component
public class ScrapperHttpClient implements ScrapperClient {
    private static final String TG_CHAT_ID = "Tg-Chat-Id";

    private final RestClient restClient;

    public ScrapperHttpClient(@Value("${app.scrapper-api-url:http://localhost:8081}") String baseUrl) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
    }

    @Override
    public void registerChat(long chatId) {
        try {
            restClient.post().uri("/tg-chat/{id}", chatId).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException e) {
            if (!e.getStatusCode().isSameCodeAs(HttpStatusCode.valueOf(409))) {
                throw e;
            }
        }
    }

    @Override
    public LinkResponse addLink(long chatId, String url, List<String> tags) {
        return restClient
                .post()
                .uri("/links")
                .header(TG_CHAT_ID, Long.toString(chatId))
                .body(new AddLinkRequest(url, tags, List.of()))
                .retrieve()
                .body(LinkResponse.class);
    }

    @Override
    public LinkResponse removeLink(long chatId, String url) {
        return restClient
                .method(org.springframework.http.HttpMethod.DELETE)
                .uri("/links")
                .header(TG_CHAT_ID, Long.toString(chatId))
                .body(new RemoveLinkRequest(url))
                .retrieve()
                .body(LinkResponse.class);
    }

    @Override
    public List<LinkResponse> listLinks(long chatId) {
        try {
            ListLinksResponse response = restClient
                    .get()
                    .uri("/links")
                    .header(TG_CHAT_ID, Long.toString(chatId))
                    .retrieve()
                    .body(ListLinksResponse.class);
            return response == null || response.links() == null ? List.of() : response.links();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode().isSameCodeAs(HttpStatusCode.valueOf(404))) {
                return List.of();
            }
            throw e;
        }
    }
}
