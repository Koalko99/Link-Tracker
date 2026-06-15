package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.model.IncomingLinkUpdate;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class LinkUpdateFilter {
    private final AiAgentProperties properties;

    public LinkUpdateFilter(AiAgentProperties properties) {
        this.properties = properties;
    }

    public boolean accepts(IncomingLinkUpdate update) {
        if (update == null || update.description() == null) {
            return false;
        }
        String normalizedDescription = update.description().toLowerCase(Locale.ROOT);
        return hasEnoughText(update.description())
                && hasAllowedAuthor(update.author())
                && hasNoStopWords(normalizedDescription);
    }

    private boolean hasEnoughText(String description) {
        return description.length() >= properties.getFiltering().getMinLength();
    }

    private boolean hasAllowedAuthor(String author) {
        if (author == null || author.isBlank()) {
            return true;
        }
        String normalizedAuthor = author.toLowerCase(Locale.ROOT);
        return properties.getFiltering().getExcludedAuthors().stream()
                .map(value -> value.toLowerCase(Locale.ROOT))
                .noneMatch(normalizedAuthor::equals);
    }

    private boolean hasNoStopWords(String normalizedDescription) {
        return properties.getFiltering().getStopWords().stream()
                .filter(word -> word != null && !word.isBlank())
                .map(word -> word.toLowerCase(Locale.ROOT))
                .noneMatch(normalizedDescription::contains);
    }
}
