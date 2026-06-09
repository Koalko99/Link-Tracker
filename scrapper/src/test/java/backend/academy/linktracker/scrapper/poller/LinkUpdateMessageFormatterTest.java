package backend.academy.linktracker.scrapper.poller;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.api.Test;

class LinkUpdateMessageFormatterTest {
    private final LinkUpdateMessageFormatter formatter = new LinkUpdateMessageFormatter();

    @Test
    void formatsGitHubIssueMessageWithRequiredFields() {
        LinkUpdateEvent event = new LinkUpdateEvent(
                UpdateSource.GITHUB,
                "Issue",
                "Bug report",
                "octocat",
                Instant.parse("2026-06-09T12:00:00Z"),
                "Broken scenario");

        String message = formatter.format(event);

        assertThat(message)
                .contains("GitHub update: Issue")
                .contains("Title: Bug report")
                .contains("User: octocat")
                .contains("Created at: 2026-06-09T12:00:00Z")
                .contains("Preview: Broken scenario");
    }

    @Test
    void previewIsLimitedToTwoHundredCharacters() {
        String preview = UpdateText.preview("<p>" + "a".repeat(250) + "</p>");

        assertThat(preview).hasSize(200).doesNotContain("<p>");
    }
}
