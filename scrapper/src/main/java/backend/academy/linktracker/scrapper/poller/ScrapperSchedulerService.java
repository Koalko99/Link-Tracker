package backend.academy.linktracker.scrapper.poller;

import backend.academy.linktracker.scrapper.client.LinkUpdate;
import backend.academy.linktracker.scrapper.client.LinkUpdateSender;
import backend.academy.linktracker.scrapper.metrics.ScrapperMetrics;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.properties.SchedulerProperties;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;

@Slf4j
@Service
public class ScrapperSchedulerService {
    private final LinkRepository linkRepository;
    private final List<LinkUpdateHandler> handlers;
    private final LinkUpdateSender updateSender;
    private final LinkUpdateMessageFormatter formatter;
    private final SchedulerProperties properties;
    private final ScrapperMetrics metrics;

    public ScrapperSchedulerService(
            LinkRepository linkRepository,
            List<LinkUpdateHandler> handlers,
            LinkUpdateSender updateSender,
            LinkUpdateMessageFormatter formatter,
            SchedulerProperties properties,
            ScrapperMetrics metrics) {
        this.linkRepository = linkRepository;
        this.handlers = handlers;
        this.updateSender = updateSender;
        this.formatter = formatter;
        this.properties = properties;
        this.metrics = metrics;
    }

    @Scheduled(fixedDelayString = "${app.scheduler.interval:PT30S}")
    public void pollUpdates() {
        int offset = 0;
        int batchSize = properties.getBatchSize();
        while (true) {
            long startedNanos = System.nanoTime();
            List<TrackedLink> batch;
            try {
                batch = linkRepository.getTrackedLinks(batchSize, offset);
            } finally {
                metrics.recordDuration("database", "links", startedNanos);
            }
            if (batch.isEmpty()) {
                return;
            }
            processBatch(batch);
            offset += batchSize;
        }
    }

    void processBatch(List<TrackedLink> batch) {
        if (properties.getThreads() == 1 || batch.size() == 1) {
            batch.forEach(this::processLinkSafely);
            return;
        }
        ExecutorService executor = Executors.newFixedThreadPool(properties.getThreads());
        try {
            List<? extends Future<?>> futures = batch.stream()
                    .map(link -> executor.submit(() -> processLinkSafely(link)))
                    .toList();
            for (Future<?> future : futures) {
                waitFor(future);
            }
        } finally {
            executor.shutdown();
        }
    }

    private void processLinkSafely(TrackedLink trackedLink) {
        try {
            processLink(trackedLink);
        } catch (WebClientResponseException e) {
            reportFailure(trackedLink, "external API returned " + e.getStatusCode());
        } catch (WebClientRequestException e) {
            reportFailure(trackedLink, e.getMessage());
        } catch (RuntimeException e) {
            reportFailure(trackedLink, e.getMessage());
        }
    }

    private void processLink(TrackedLink trackedLink) {
        Optional<LinkUpdateHandler> handler = handlers.stream()
                .filter(candidate -> candidate.supports(trackedLink.link().getUrl()))
                .findFirst();
        if (handler.isEmpty()) {
            return;
        }
        String source = ScrapperMetrics.trackedSource(trackedLink.link().getUrl());
        long startedNanos = System.nanoTime();
        PollingResult result;
        try {
            result = handler.orElseThrow().poll(trackedLink.link());
        } finally {
            metrics.recordDuration("external_source", source, startedNanos);
        }
        if (!result.lastUpdated().equals(trackedLink.link().getLastUpdated())) {
            long updateStartedNanos = System.nanoTime();
            linkRepository.updateLastUpdated(
                    trackedLink.chatId(), trackedLink.link().getUrl(), result.lastUpdated());
            metrics.recordDuration("database", "links", updateStartedNanos);
        }
        for (LinkUpdateEvent event : result.updates()) {
            updateSender.send(new LinkUpdate(
                    trackedLink.link().getId(),
                    trackedLink.link().getUrl(),
                    formatter.format(event),
                    event.username(),
                    List.of(trackedLink.chatId())));
        }
    }

    private void reportFailure(TrackedLink trackedLink, String reason) {
        log.warn(
                "link_processing_failed chatId={} url={} reason={}",
                trackedLink.chatId(),
                trackedLink.link().getUrl(),
                reason);
        try {
            updateSender.send(new LinkUpdate(
                    trackedLink.link().getId(),
                    trackedLink.link().getUrl(),
                    formatter.formatFailure(UpdateText.fallback(reason, "unknown error")),
                    List.of(trackedLink.chatId())));
        } catch (RuntimeException e) {
            log.warn(
                    "link_processing_failure_report_failed chatId={} url={}",
                    trackedLink.chatId(),
                    trackedLink.link().getUrl(),
                    e);
        }
    }

    private static void waitFor(Future<?> future) {
        try {
            future.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (java.util.concurrent.ExecutionException e) {
            log.warn("parallel_link_processing_failed", e);
        }
    }
}
