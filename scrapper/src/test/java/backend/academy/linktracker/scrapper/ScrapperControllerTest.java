package backend.academy.linktracker.scrapper;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.scrapper.cache.NoopLinkListCache;
import backend.academy.linktracker.scrapper.controller.ScrapperController;
import backend.academy.linktracker.scrapper.metrics.ScrapperMetrics;
import backend.academy.linktracker.scrapper.repository.inmemory.InMemoryChatRepository;
import backend.academy.linktracker.scrapper.repository.inmemory.InMemoryLinkRepository;
import backend.academy.linktracker.scrapper.service.LinkService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class ScrapperControllerTest {
    private static final long CHAT_ID = 1L;
    private static final long UNKNOWN_CHAT_ID = 999L;
    private static final String URL = "https://github.com/spring-projects/spring-framework";

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        InMemoryLinkRepository linkRepository = new InMemoryLinkRepository();
        ScrapperMetrics metrics = new ScrapperMetrics(new SimpleMeterRegistry(), linkRepository);
        ScrapperController controller = new ScrapperController(
                new InMemoryChatRepository(),
                new LinkService(linkRepository, new NoopLinkListCache(), metrics),
                metrics);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void addAndGetLink() throws Exception {
        registerChat(CHAT_ID);
        addLink(CHAT_ID, URL);

        mockMvc.perform(get("/links").header("Tg-Chat-Id", CHAT_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.links[0].url").value(URL));
    }

    @Test
    void addAndRemoveLink() throws Exception {
        registerChat(CHAT_ID);
        addLink(CHAT_ID, URL);

        mockMvc.perform(delete("/links")
                        .header("Tg-Chat-Id", CHAT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(removeLinkJson(URL)))
                .andExpect(status().isOk());

        mockMvc.perform(get("/links").header("Tg-Chat-Id", CHAT_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(0))
                .andExpect(jsonPath("$.links", hasSize(0)));
    }

    @Test
    void removeLinkFromUnknownChatDoesNotTouchExistingLink() throws Exception {
        registerChat(CHAT_ID);
        addLink(CHAT_ID, URL);

        mockMvc.perform(delete("/links")
                        .header("Tg-Chat-Id", UNKNOWN_CHAT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(removeLinkJson(URL)))
                .andExpect(status().isNotFound());

        mockMvc.perform(get("/links").header("Tg-Chat-Id", CHAT_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(1))
                .andExpect(jsonPath("$.links[0].url").value(URL));
    }

    @Test
    void addLinkToUnknownChatReturnsNotOk() throws Exception {
        registerChat(CHAT_ID);

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", 2L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addLinkJson(URL)))
                .andExpect(status().is(not(200)));
    }

    @Test
    void cannotAddLinkToDeletedChat() throws Exception {
        registerChat(CHAT_ID);

        mockMvc.perform(delete("/tg-chat/{id}", CHAT_ID)).andExpect(status().isOk());

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", CHAT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addLinkJson(URL)))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteUnknownChatReturnsNotFound() throws Exception {
        mockMvc.perform(delete("/tg-chat/{id}", CHAT_ID)).andExpect(status().isNotFound());
    }

    @Test
    void duplicateLinkReturnsConflict() throws Exception {
        registerChat(CHAT_ID);
        addLink(CHAT_ID, URL);

        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", CHAT_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addLinkJson(URL)))
                .andExpect(status().isConflict());
    }

    private void registerChat(long chatId) throws Exception {
        mockMvc.perform(post("/tg-chat/{id}", chatId)).andExpect(status().isOk());
    }

    private void addLink(long chatId, String url) throws Exception {
        mockMvc.perform(post("/links")
                        .header("Tg-Chat-Id", chatId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addLinkJson(url)))
                .andExpect(status().isOk());
    }

    private static String addLinkJson(String url) {
        return """
                {
                  "link": "%s",
                  "tags": ["work", "docs"],
                  "filters": []
                }
                """.formatted(url);
    }

    private static String removeLinkJson(String url) {
        return """
                {
                  "link": "%s"
                }
                """.formatted(url);
    }
}
