package backend.academy.linktracker.scrapper.poller;

import backend.academy.linktracker.scrapper.client.GitHubClient;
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
public class GitHubPollerService {
    private final GitHubClient gitHubClient;
    private final LinkRepository linkRepository;
    private final LinkUpdateNotifier notifier;

    public GitHubPollerService(GitHubClient gitHubClient, LinkRepository linkRepository, LinkUpdateNotifier notifier) {
        this.gitHubClient = gitHubClient;
        this.linkRepository = linkRepository;
        this.notifier = notifier;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.interval:PT30S}")
    public void pollGitHub() {
        for (Long chatId : linkRepository.getAllChatIds()) {
            for (Link link : linkRepository.getLinks(chatId)) {
                GitHubRepo repo = parseGitHubRepo(link.getUrl());
                if (repo == null) {
                    continue;
                }
                pollLink(chatId, link, repo);
            }
        }
    }

    private void pollLink(Long chatId, Link link, GitHubRepo repo) {
        try {
            String lastUpdated = gitHubClient.fetchLastUpdated(repo.owner(), repo.name());
            if (lastUpdated == null || lastUpdated.isBlank()) {
                return;
            }
            if (link.getLastUpdated().isBlank()) {
                linkRepository.updateLastUpdated(chatId, link.getUrl(), lastUpdated);
                return;
            }
            if (!lastUpdated.equals(link.getLastUpdated())) {
                linkRepository.updateLastUpdated(chatId, link.getUrl(), lastUpdated);
                notifier.notifyChange(chatId, link.getUrl(), "Обнаружено обновление в репозитории GitHub");
            }
        } catch (WebClientResponseException e) {
            log.warn("github_poll_failed chatId={} url={} status={}", chatId, link.getUrl(), e.getStatusCode());
        } catch (WebClientRequestException e) {
            log.warn("github_poll_request_failed chatId={} url={} error={}", chatId, link.getUrl(), e.getMessage());
        }
    }

    private static GitHubRepo parseGitHubRepo(String url) {
        try {
            URI uri = URI.create(url);
            if (!"github.com".equalsIgnoreCase(uri.getHost())) {
                return null;
            }
            String[] parts = uri.getPath().split("/");
            if (parts.length < 3) {
                return null;
            }
            return new GitHubRepo(parts[1], parts[2]);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private record GitHubRepo(String owner, String name) {}
}
