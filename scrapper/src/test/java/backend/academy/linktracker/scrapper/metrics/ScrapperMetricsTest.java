package backend.academy.linktracker.scrapper.metrics;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ScrapperMetricsTest {

    @Test
    void recordsApiDurationAndTrackedLinksMetrics() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        ScrapperMetrics metrics = new ScrapperMetrics(registry, new FakeLinkRepository());

        metrics.recordApiRequest("bot");
        metrics.recordDuration("external_source", "github", System.nanoTime());

        assertThat(registry.find("api_requests").tag("source", "bot").counter().count())
                .isEqualTo(1);
        assertThat(registry.find("request_duration_ms_total")
                        .tag("scope_type", "github")
                        .summary()
                        .count())
                .isEqualTo(1);
        assertThat(registry.find("links_on_track_total")
                        .tag("tracked_source", "github")
                        .gauge()
                        .value())
                .isEqualTo(1);
        assertThat(registry.find("links_on_track_total")
                        .tag("tracked_source", "stackoverflow")
                        .gauge()
                        .value())
                .isEqualTo(1);
    }

    private static class FakeLinkRepository implements LinkRepository {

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
            if (offset > 0) {
                return List.of();
            }
            return List.of(
                    new TrackedLink(1L, new Link("https://github.com/acme/app", List.of(), List.of())),
                    new TrackedLink(2L, new Link("https://stackoverflow.com/questions/1", List.of(), List.of())));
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
        public void updateLastUpdated(Long chatId, String url, String lastUpdated) {}
    }
}
