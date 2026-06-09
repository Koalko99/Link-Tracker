package backend.academy.linktracker.scrapper.poller;

import backend.academy.linktracker.scrapper.client.StackOverflowClient;
import backend.academy.linktracker.scrapper.model.Link;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class StackOverflowPollerService implements LinkUpdateHandler {
    private final StackOverflowClient stackOverflowClient;

    public StackOverflowPollerService(StackOverflowClient stackOverflowClient) {
        this.stackOverflowClient = stackOverflowClient;
    }

    @Override
    public boolean supports(String url) {
        return parseQuestionId(url) != null;
    }

    @Override
    public PollingResult poll(Link link) {
        String questionId = parseQuestionId(link.getUrl());
        if (questionId == null) {
            return new PollingResult(link.getLastUpdated(), List.of());
        }
        StackOverflowClient.StackOverflowQuestionResponse question = stackOverflowClient.fetchQuestion(questionId);
        String title = question == null
                ? "StackOverflow question"
                : UpdateText.fallback(question.title(), "StackOverflow question");
        List<LinkUpdateEvent> fetchedEvents = collectEvents(questionId, title);
        return PollingResult.fromEvents(fetchedEvents, link.getLastUpdated(), StackOverflowPollerService::parseCursor);
    }

    private List<LinkUpdateEvent> collectEvents(String questionId, String title) {
        List<LinkUpdateEvent> answers = stackOverflowClient.fetchAnswers(questionId).stream()
                .map(answer -> new LinkUpdateEvent(
                        UpdateSource.STACK_OVERFLOW,
                        "Answer",
                        title,
                        answer.owner() == null
                                ? "unknown"
                                : UpdateText.fallback(answer.owner().displayName(), "unknown"),
                        Instant.ofEpochSecond(answer.creationDate()),
                        UpdateText.preview(answer.body())))
                .toList();
        List<LinkUpdateEvent> comments = stackOverflowClient.fetchComments(questionId).stream()
                .map(comment -> new LinkUpdateEvent(
                        UpdateSource.STACK_OVERFLOW,
                        "Comment",
                        title,
                        comment.owner() == null
                                ? "unknown"
                                : UpdateText.fallback(comment.owner().displayName(), "unknown"),
                        Instant.ofEpochSecond(comment.creationDate()),
                        UpdateText.preview(comment.body())))
                .toList();
        return java.util.stream.Stream.concat(answers.stream(), comments.stream())
                .toList();
    }

    private static Instant parseCursor(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value);
        } catch (RuntimeException ignored) {
            try {
                return Instant.ofEpochSecond(Long.parseLong(value));
            } catch (NumberFormatException e) {
                log.debug("stackoverflow_cursor_parse_failed value={}", value);
                return null;
            }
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
