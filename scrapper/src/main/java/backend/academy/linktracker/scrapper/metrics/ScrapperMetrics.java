package backend.academy.linktracker.scrapper.metrics;

import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.net.URI;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

@Component
public class ScrapperMetrics {
    private static final int GAUGE_BATCH_SIZE = 500;
    private static final double[] DURATION_BUCKETS_MS = {10, 25, 50, 100, 250, 500, 1000, 2500, 5000, 10000};

    private final MeterRegistry meterRegistry;
    private final LinkRepository linkRepository;

    public ScrapperMetrics(MeterRegistry meterRegistry, LinkRepository linkRepository) {
        this.meterRegistry = meterRegistry;
        this.linkRepository = linkRepository;
        registerTrackedLinksGauge("github");
        registerTrackedLinksGauge("stackoverflow");
        registerTrackedLinksGauge("other");
    }

    public void recordApiRequest(String source) {
        Counter.builder("api_requests")
                .description("Incoming Scrapper API requests")
                .tag("source", source)
                .register(meterRegistry)
                .increment();
    }

    public void recordDuration(String scope, String scopeType, long startedNanos) {
        DistributionSummary.builder("request_duration_ms_total")
                .description("Scrapper operation duration in milliseconds")
                .baseUnit("milliseconds")
                .tag("scope", scope)
                .tag("scope_type", scopeType)
                .serviceLevelObjectives(DURATION_BUCKETS_MS)
                .publishPercentileHistogram()
                .register(meterRegistry)
                .record(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedNanos));
    }

    public static String trackedSource(String url) {
        try {
            String host = URI.create(url).getHost();
            if (host == null) {
                return "other";
            }
            String normalized = host.toLowerCase(java.util.Locale.ROOT);
            if (normalized.equals("github.com")) {
                return "github";
            }
            if (normalized.endsWith("stackoverflow.com")) {
                return "stackoverflow";
            }
            return "other";
        } catch (IllegalArgumentException e) {
            return "other";
        }
    }

    private void registerTrackedLinksGauge(String trackedSource) {
        Gauge.builder("links_on_track_total", () -> countTrackedLinks(trackedSource))
                .description("Links currently tracked by source")
                .tag("tracked_source", trackedSource)
                .register(meterRegistry);
    }

    private long countTrackedLinks(String trackedSource) {
        long count = 0;
        int offset = 0;
        while (true) {
            List<TrackedLink> batch = linkRepository.getTrackedLinks(GAUGE_BATCH_SIZE, offset);
            if (batch.isEmpty()) {
                return count;
            }
            count += batch.stream()
                    .filter(link ->
                            trackedSource.equals(trackedSource(link.link().getUrl())))
                    .count();
            offset += GAUGE_BATCH_SIZE;
        }
    }
}
