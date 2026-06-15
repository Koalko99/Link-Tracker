package backend.academy.linktracker.ai.service;

import backend.academy.linktracker.ai.model.Priority;
import backend.academy.linktracker.ai.model.ProcessedLinkUpdate;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import jakarta.annotation.PreDestroy;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class LinkUpdateGroupingService {
    private final ProcessedLinkUpdatePublisher publisher;
    private final AiAgentProperties properties;
    private final ScheduledExecutorService scheduler;
    private final Map<Long, PendingGroup> groups = new ConcurrentHashMap<>();

    @Autowired
    public LinkUpdateGroupingService(ProcessedLinkUpdatePublisher publisher, AiAgentProperties properties) {
        this(publisher, properties, Executors.newSingleThreadScheduledExecutor());
    }

    LinkUpdateGroupingService(
            ProcessedLinkUpdatePublisher publisher, AiAgentProperties properties, ScheduledExecutorService scheduler) {
        this.publisher = publisher;
        this.properties = properties;
        this.scheduler = scheduler;
    }

    public void accept(ProcessedLinkUpdate update) {
        if (update == null || update.tgChatIds() == null || update.tgChatIds().isEmpty()) {
            return;
        }
        update.tgChatIds().stream().filter(chatId -> chatId != null).forEach(chatId -> addToGroup(chatId, update));
    }

    @PreDestroy
    public void shutdown() {
        scheduler.shutdownNow();
    }

    private void addToGroup(Long chatId, ProcessedLinkUpdate update) {
        groups.compute(chatId, (key, group) -> {
            PendingGroup pendingGroup = group == null ? new PendingGroup() : group;
            pendingGroup.updates.add(updateForSingleChat(update, chatId));
            if (group == null) {
                scheduler.schedule(() -> flush(chatId), properties.getGrouping().getWindowMs(), TimeUnit.MILLISECONDS);
            }
            return pendingGroup;
        });
    }

    private void flush(Long chatId) {
        Optional.ofNullable(groups.remove(chatId))
                .map(group -> group.updates)
                .filter(updates -> !updates.isEmpty())
                .map(LinkUpdateGroupingService::toOutputUpdate)
                .ifPresent(publisher::publish);
    }

    private static ProcessedLinkUpdate updateForSingleChat(ProcessedLinkUpdate update, Long chatId) {
        return new ProcessedLinkUpdate(
                update.id(), update.url(), update.description(), List.of(chatId), update.priority());
    }

    private static ProcessedLinkUpdate toOutputUpdate(List<ProcessedLinkUpdate> updates) {
        if (updates.size() == 1) {
            return updates.getFirst();
        }
        ProcessedLinkUpdate first = updates.getFirst();
        return new ProcessedLinkUpdate(
                first.id(), first.url(), numberedDescription(updates), first.tgChatIds(), maxPriority(updates));
    }

    private static String numberedDescription(List<ProcessedLinkUpdate> updates) {
        StringBuilder description = new StringBuilder();
        for (int i = 0; i < updates.size(); i++) {
            if (!description.isEmpty()) {
                description.append(System.lineSeparator());
            }
            description.append(i + 1).append(". ").append(updates.get(i).description());
        }
        return description.toString();
    }

    private static Priority maxPriority(List<ProcessedLinkUpdate> updates) {
        return updates.stream()
                .map(ProcessedLinkUpdate::priority)
                .max(Comparator.comparingInt(Priority::ordinal))
                .orElse(Priority.MEDIUM);
    }

    private static final class PendingGroup {
        private final List<ProcessedLinkUpdate> updates = new ArrayList<>();
    }
}
