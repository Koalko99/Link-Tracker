package backend.academy.linktracker.ai.service;

import static org.assertj.core.api.Assertions.assertThat;

import backend.academy.linktracker.ai.model.IncomingLinkUpdate;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LinkUpdateProcessorTest {
    private LinkUpdateProcessor processor;

    @BeforeEach
    void setUp() {
        AiAgentProperties properties = new AiAgentProperties();
        properties.getFiltering().setStopWords(List.of("spam", "promo"));
        properties.getFiltering().setExcludedAuthors(List.of("bot-user"));
        properties.getFiltering().setMinLength(20);
        properties.getSummarization().setThreshold(30);
        processor = new LinkUpdateProcessor(
                new LinkUpdateFilter(properties), new ThresholdLinkUpdateSummarizer(properties));
    }

    @Test
    void filtersUpdateByStopWord() {
        IncomingLinkUpdate update = update("Important spam update with enough content", "alice");

        assertThat(processor.process(update)).isEmpty();
    }

    @Test
    void filtersUpdateByAuthor() {
        IncomingLinkUpdate update = update("Important update with enough content", "bot-user");

        assertThat(processor.process(update)).isEmpty();
    }

    @Test
    void filtersUpdateByMinimumLength() {
        IncomingLinkUpdate update = update("Too short", "alice");

        assertThat(processor.process(update)).isEmpty();
    }

    @Test
    void acceptsValidUpdate() {
        IncomingLinkUpdate update = update("Important update with enough content", "alice");

        assertThat(processor.process(update)).hasValueSatisfying(processed -> assertThat(processed.description())
                .isEqualTo("Important update with enough c..."));
    }

    @Test
    void summarizesLongText() {
        IncomingLinkUpdate update = update("A long update that should be summarized after filtering", "alice");

        assertThat(processor.process(update)).hasValueSatisfying(processed -> assertThat(processed.description())
                .isEqualTo("A long update that should be s..."));
    }

    @Test
    void keepsShortTextWithoutChanges() {
        IncomingLinkUpdate update = update("Short but valid update text", "alice");

        assertThat(processor.process(update)).hasValueSatisfying(processed -> assertThat(processed.description())
                .isEqualTo("Short but valid update text"));
    }

    private static IncomingLinkUpdate update(String description, String author) {
        return new IncomingLinkUpdate(1L, "https://github.com/acme/app", description, author, List.of(123L));
    }
}
