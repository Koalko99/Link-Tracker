package backend.academy.linktracker.ai.service;

import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

import backend.academy.linktracker.ai.model.Priority;
import backend.academy.linktracker.ai.model.ProcessedLinkUpdate;
import backend.academy.linktracker.ai.properties.AiAgentProperties;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

class LinkUpdateGroupingServiceTest {
    private ProcessedLinkUpdatePublisher publisher;
    private LinkUpdateGroupingService groupingService;

    @BeforeEach
    void setUp() {
        AiAgentProperties properties = new AiAgentProperties();
        properties.getGrouping().setWindowMs(50);
        publisher = Mockito.mock(ProcessedLinkUpdatePublisher.class);
        groupingService = new LinkUpdateGroupingService(publisher, properties);
    }

    @AfterEach
    void tearDown() {
        groupingService.shutdown();
    }

    @Test
    void groupsSeveralUpdatesForSameChatIntoNumberedMessage() {
        groupingService.accept(update(1L, "first update", List.of(111L), Priority.LOW));
        groupingService.accept(update(2L, "second update", List.of(111L), Priority.HIGH));

        ArgumentCaptor<ProcessedLinkUpdate> captor = ArgumentCaptor.forClass(ProcessedLinkUpdate.class);
        verify(publisher, timeout(1000)).publish(captor.capture());

        ProcessedLinkUpdate published = captor.getValue();
        org.assertj.core.api.Assertions.assertThat(published.id()).isEqualTo(1L);
        org.assertj.core.api.Assertions.assertThat(published.tgChatIds()).containsExactly(111L);
        org.assertj.core.api.Assertions.assertThat(published.description())
                .isEqualTo("1. first update" + System.lineSeparator() + "2. second update");
        org.assertj.core.api.Assertions.assertThat(published.priority()).isEqualTo(Priority.HIGH);
    }

    @Test
    void publishesSingleUpdateWithoutGroupingChanges() {
        ProcessedLinkUpdate update = update(1L, "single update", List.of(111L), Priority.MEDIUM);

        groupingService.accept(update);

        verify(publisher, timeout(1000)).publish(update);
        verifyNoMoreInteractions(publisher);
    }

    @Test
    void splitsUpdateWithSeveralChatsIntoSeparateChatGroups() {
        groupingService.accept(update(1L, "first update", List.of(111L, 222L), Priority.MEDIUM));
        groupingService.accept(update(2L, "second update", List.of(111L), Priority.LOW));

        ArgumentCaptor<ProcessedLinkUpdate> captor = ArgumentCaptor.forClass(ProcessedLinkUpdate.class);
        verify(publisher, timeout(1000).times(2)).publish(captor.capture());

        org.assertj.core.api.Assertions.assertThat(captor.getAllValues())
                .anySatisfy(published -> {
                    org.assertj.core.api.Assertions.assertThat(published.tgChatIds())
                            .containsExactly(111L);
                    org.assertj.core.api.Assertions.assertThat(published.description())
                            .isEqualTo("1. first update" + System.lineSeparator() + "2. second update");
                })
                .anySatisfy(published -> {
                    org.assertj.core.api.Assertions.assertThat(published.tgChatIds())
                            .containsExactly(222L);
                    org.assertj.core.api.Assertions.assertThat(published.description())
                            .isEqualTo("first update");
                });
    }

    private static ProcessedLinkUpdate update(Long id, String description, List<Long> tgChatIds, Priority priority) {
        return new ProcessedLinkUpdate(id, "https://github.com/acme/app", description, tgChatIds, priority);
    }
}
