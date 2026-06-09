package backend.academy.linktracker.scrapper.poller;

import java.time.Instant;

public record LinkUpdateEvent(
        UpdateSource source, String type, String title, String username, Instant createdAt, String preview) {}
