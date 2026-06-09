package backend.academy.linktracker.scrapper.poller;

import backend.academy.linktracker.scrapper.client.GitHubClient;
import backend.academy.linktracker.scrapper.model.Link;
import java.net.URI;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class GitHubPollerService implements LinkUpdateHandler {
    private final GitHubClient gitHubClient;

    public GitHubPollerService(GitHubClient gitHubClient) {
        this.gitHubClient = gitHubClient;
    }

    @Override
    public boolean supports(String url) {
        return parseGitHubRepo(url) != null;
    }

    @Override
    public PollingResult poll(Link link) {
        GitHubRepo repo = parseGitHubRepo(link.getUrl());
        if (repo == null) {
            return new PollingResult(link.getLastUpdated(), List.of());
        }
        List<LinkUpdateEvent> fetchedEvents = collectEvents(repo);
        return PollingResult.fromEvents(fetchedEvents, link.getLastUpdated(), GitHubPollerService::parseInstant);
    }

    private List<LinkUpdateEvent> collectEvents(GitHubRepo repo) {
        List<LinkUpdateEvent> issues = gitHubClient.fetchIssues(repo.owner(), repo.name()).stream()
                .filter(issue -> issue.pullRequest() == null)
                .map(issue -> new LinkUpdateEvent(
                        UpdateSource.GITHUB,
                        "Issue",
                        UpdateText.fallback(issue.title(), "GitHub Issue"),
                        issue.user() == null
                                ? "unknown"
                                : UpdateText.fallback(issue.user().login(), "unknown"),
                        Instant.parse(issue.createdAt()),
                        UpdateText.preview(issue.body())))
                .toList();
        List<LinkUpdateEvent> pullRequests = gitHubClient.fetchPullRequests(repo.owner(), repo.name()).stream()
                .map(pr -> new LinkUpdateEvent(
                        UpdateSource.GITHUB,
                        "Pull Request",
                        UpdateText.fallback(pr.title(), "GitHub Pull Request"),
                        pr.user() == null
                                ? "unknown"
                                : UpdateText.fallback(pr.user().login(), "unknown"),
                        Instant.parse(pr.createdAt()),
                        UpdateText.preview(pr.body())))
                .toList();
        return java.util.stream.Stream.concat(issues.stream(), pullRequests.stream())
                .toList();
    }

    private static Instant parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            log.debug("github_cursor_parse_failed value={}", value);
            return null;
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
