package backend.academy.linktracker.scrapper.poller;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import org.springframework.stereotype.Component;

@Component
public class LinkUpdateMessageFormatter {
    private static final DateTimeFormatter FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME.withZone(ZoneOffset.UTC);

    public String format(LinkUpdateEvent event) {
        return "%s update: %s%nTitle: %s%nUser: %s%nCreated at: %s%nPreview: %s"
                .formatted(
                        sourceName(event.source()),
                        event.type(),
                        event.title(),
                        event.username(),
                        FORMATTER.format(event.createdAt()),
                        event.preview());
    }

    public String formatFailure(String reason) {
        return "Link processing failed: " + reason;
    }

    private static String sourceName(UpdateSource source) {
        return switch (source) {
            case GITHUB -> "GitHub";
            case STACK_OVERFLOW -> "StackOverflow";
        };
    }
}
