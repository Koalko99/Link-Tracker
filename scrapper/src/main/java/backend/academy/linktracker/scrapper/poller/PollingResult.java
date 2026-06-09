package backend.academy.linktracker.scrapper.poller;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

public record PollingResult(String lastUpdated, List<LinkUpdateEvent> updates) {

    public PollingResult {
        updates = updates == null ? List.of() : List.copyOf(updates);
    }

    public static PollingResult fromEvents(
            List<LinkUpdateEvent> fetchedEvents, String previousLastUpdated, Function<String, Instant> cursorParser) {
        Instant cursor = cursorParser.apply(previousLastUpdated);
        List<LinkUpdateEvent> newEvents = fetchedEvents.stream()
                .filter(event -> cursor == null || event.createdAt().isAfter(cursor))
                .sorted(Comparator.comparing(LinkUpdateEvent::createdAt))
                .toList();
        String lastUpdated = fetchedEvents.stream()
                .map(LinkUpdateEvent::createdAt)
                .max(Comparator.naturalOrder())
                .map(Instant::toString)
                .orElse(previousLastUpdated);
        return new PollingResult(lastUpdated, cursor == null ? List.of() : newEvents);
    }
}
