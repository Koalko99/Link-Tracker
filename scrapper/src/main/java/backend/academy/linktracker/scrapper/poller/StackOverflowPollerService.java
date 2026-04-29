package backend.academy.linktracker.scrapper.poller;

import backend.academy.linktracker.scrapper.client.StackOverflowClient;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.net.URI;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

@Slf4j
@Service
public class StackOverflowPollerService {
    private final StackOverflowClient stackOverflowClient;
    private final LinkRepository linkRepository;
    private final LinkUpdateNotifier notifier;

    public StackOverflowPollerService(
            StackOverflowClient stackOverflowClient, LinkRepository linkRepository, LinkUpdateNotifier notifier) {
        this.stackOverflowClient = stackOverflowClient;
        this.linkRepository = linkRepository;
        this.notifier = notifier;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.interval:PT30S}")
    public void pollStackOverflow() {
        for (Long chatId : linkRepository.getAllChatIds()) {
            for (Link link : linkRepository.getLinks(chatId)) {
                String questionId = parseQuestionId(link.getUrl());
                if (questionId == null) {
                    continue;
                }
                pollLink(chatId, link, questionId);
            }
        }
    }

    private void pollLink(Long chatId, Link link, String questionId) {
        try {
            String lastUpdated = stackOverflowClient.fetchLastUpdated(questionId);
            if (lastUpdated == null || lastUpdated.isBlank()) {
                return;
            }
            if (link.getLastUpdated().isBlank()) {
                linkRepository.updateLastUpdated(chatId, link.getUrl(), lastUpdated);
                return;
            }
            if (!lastUpdated.equals(link.getLastUpdated())) {
                linkRepository.updateLastUpdated(chatId, link.getUrl(), lastUpdated);
                notifier.notifyChange(chatId, link.getUrl(), "Обнаружено обновление в вопросе StackOverflow");
            }
        } catch (WebClientResponseException e) {
            log.warn("stackoverflow_poll_failed chatId={} url={} status={}", chatId, link.getUrl(), e.getStatusCode());
        } catch (WebClientRequestException e) {
            log.warn(
                    "stackoverflow_poll_request_failed chatId={} url={} error={}",
                    chatId,
                    link.getUrl(),
                    e.getMessage());
        }
    }

    private static String parseQuestionId(String url) {
        try {
            URI uri = URI.create(url);
            String host = uri.getHost();
            if (host == null || !host.endsWith("stackoverflow.com")) {
                return null;
            }
            String[] parts = uri.getPath().split("/");
            for (int i = 0; i < parts.length - 1; i++) {
                if ("questions".equals(parts[i]) && !parts[i + 1].isBlank()) {
                    return parts[i + 1];
                }
            }
            return null;
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
