package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.model.Priority;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Component;

@Component
public class LinkUpdatePrioritizer {
    private final AiAgentProperties properties;

    public LinkUpdatePrioritizer(AiAgentProperties properties) {
        this.properties = properties;
    }

    public Priority prioritize(String description) {
        String normalizedDescription = description == null ? "" : description.toLowerCase(Locale.ROOT);
        if (containsAny(normalizedDescription, properties.getPrioritization().getHighKeywords())) {
            return Priority.HIGH;
        }
        if (containsAny(normalizedDescription, properties.getPrioritization().getLowKeywords())) {
            return Priority.LOW;
        }
        return Priority.MEDIUM;
    }

    private static boolean containsAny(String normalizedDescription, List<String> keywords) {
        return keywords.stream()
                .filter(keyword -> keyword != null && !keyword.isBlank())
                .map(keyword -> keyword.toLowerCase(Locale.ROOT))
                .anyMatch(normalizedDescription::contains);
    }
}
