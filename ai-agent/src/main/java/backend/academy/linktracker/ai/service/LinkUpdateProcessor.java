package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.model.IncomingLinkUpdate;
import backend.academy.linktracker.ai.model.Priority;
import backend.academy.linktracker.ai.model.ProcessedLinkUpdate;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class LinkUpdateProcessor {
    private final LinkUpdateFilter filter;
    private final LinkUpdateSummarizer summarizer;

    public LinkUpdateProcessor(LinkUpdateFilter filter, LinkUpdateSummarizer summarizer) {
        this.filter = filter;
        this.summarizer = summarizer;
    }

    public Optional<ProcessedLinkUpdate> process(IncomingLinkUpdate update) {
        if (!filter.accepts(update)) {
            return Optional.empty();
        }
        return Optional.of(new ProcessedLinkUpdate(
                update.id(),
                update.url(),
                summarizer.summarize(update.description()),
                update.tgChatIds(),
                Priority.HIGH));
    }
}
