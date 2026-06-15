package backend.academy.linktracker.ai.properties;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "ai-agent")
public class AiAgentProperties {
    @Valid
    private Filtering filtering = new Filtering();

    @Valid
    private Summarization summarization = new Summarization();

    @Valid
    private Prioritization prioritization = new Prioritization();

    @Valid
    private Grouping grouping = new Grouping();

    @Getter
    @Setter
    public static class Filtering {
        private List<String> stopWords = new ArrayList<>();
        private List<String> excludedAuthors = new ArrayList<>();

        @Min(0)
        private int minLength = 20;
    }

    @Getter
    @Setter
    public static class Summarization {
        @Min(1)
        private int threshold = 500;
    }

    @Getter
    @Setter
    public static class Prioritization {
        private List<String> highKeywords = new ArrayList<>(List.of("critical", "urgent", "breaking", "security"));
        private List<String> lowKeywords = new ArrayList<>(List.of("minor", "typo", "chore", "docs"));
    }

    @Getter
    @Setter
    public static class Grouping {
        @Min(1)
        private long windowMs = 30000;
    }
}
