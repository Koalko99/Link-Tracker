package backend.academy.linktracker.scrapper.poller;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.client.LinkUpdate;
import backend.academy.linktracker.scrapper.client.LinkUpdateSender;
import backend.academy.linktracker.scrapper.metrics.ScrapperMetrics;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ScrapperSchedulerServiceTest {

    @Test
    void failedLinkDoesNotStopRestOfBatchAndFailureIsReported() {
        FakeRepository repository = new FakeRepository();
        RecordingSender sender = new RecordingSender();
        SchedulerProperties properties = new SchedulerProperties();
        properties.setBatchSize(100);
        properties.setThreads(2);
        ScrapperMetrics metrics = new ScrapperMetrics(new SimpleMeterRegistry(), repository);
        ScrapperSchedulerService scheduler = new ScrapperSchedulerService(
                repository, List.of(new TestHandler()), sender, new LinkUpdateMessageFormatter(), properties, metrics);

        scheduler.processBatch(List.of(
                new TrackedLink(1L, new Link(1L, "https://example.com/fail", List.of(), List.of(), "")),
                new TrackedLink(2L, new Link(2L, "https://example.com/ok", List.of(), List.of(), ""))));

        assertThat(repository.updatedUrls).containsExactly("https://example.com/ok");
        assertThat(sender.updates).hasSize(1);
        assertThat(sender.updates.getFirst().getUrl()).isEqualTo("https://example.com/fail");
        assertThat(sender.updates.getFirst().getDescription()).contains("Link processing failed");
    }

    private static class TestHandler implements LinkUpdateHandler {

        @Override
        public boolean supports(String url) {
            return url.startsWith("https://example.com/");
        }

        @Override
        public PollingResult poll(Link link) {
            if (link.getUrl().endsWith("/fail")) {
                throw new IllegalStateException("boom");
            }
            return new PollingResult(Instant.parse("2026-06-09T12:00:00Z").toString(), List.of());
        }
    }

    private static class RecordingSender implements LinkUpdateSender {
        private final List<LinkUpdate> updates = new ArrayList<>();

        @Override
        public void send(LinkUpdate update) {
            updates.add(update);
        }
    }

    private static class FakeRepository implements LinkRepository {
        private final List<String> updatedUrls = new ArrayList<>();

        @Override
        public List<Link> getLinks(Long chatId) {
            return List.of();
        }

        @Override
        public Link addLink(Long chatId, String url, List<String> tags, List<String> filters) {
            return new Link(url, tags, filters);
        }

        @Override
        public Set<Long> getAllChatIds() {
            return Set.of();
        }

        @Override
        public List<TrackedLink> getTrackedLinks(int limit, int offset) {
            return List.of();
        }

        @Override
        public boolean isUrlTracked(Long chatId, String url) {
            return false;
        }

        @Override
        public Optional<Link> removeLink(Long chatId, String url) {
            return Optional.empty();
        }

        @Override
        public void updateLastUpdated(Long chatId, String url, String lastUpdated) {
            updatedUrls.add(url);
        }
    }
}
