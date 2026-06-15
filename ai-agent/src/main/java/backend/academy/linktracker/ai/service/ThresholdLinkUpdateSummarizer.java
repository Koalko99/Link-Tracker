package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.properties.AiAgentProperties;
import org.springframework.stereotype.Component;

@Component
public class ThresholdLinkUpdateSummarizer implements LinkUpdateSummarizer {
    private static final String ELLIPSIS = "...";

    private final AiAgentProperties properties;

    public ThresholdLinkUpdateSummarizer(AiAgentProperties properties) {
        this.properties = properties;
    }

    @Override
    public String summarize(String description) {
        if (description == null) {
            return "";
        }
        int threshold = properties.getSummarization().getThreshold();
        if (description.length() <= threshold) {
            return description;
        }
        return description.substring(0, threshold) + ELLIPSIS;
    }
}
