package backend.academy.linktracker.scrapper.cache;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import backend.academy.linktracker.scrapper.controller.LinkResponse;
import backend.academy.linktracker.scrapper.controller.ListLinksResponse;
import backend.academy.linktracker.scrapper.metrics.ScrapperMetrics;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.properties.LinksCacheProperties;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import backend.academy.linktracker.scrapper.service.LinkService;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisStandaloneConfiguration;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers(disabledWithoutDocker = true)
class ValkeyLinkListCacheTest {
    private static final long CHAT_ID = 42L;
    private static final String URL = "https://github.com/spring-projects/spring-framework";

    @Container
    private static final GenericContainer<?> VALKEY =
            new GenericContainer<>("valkey/valkey:8.0-alpine").withExposedPorts(6379);

    private static LettuceConnectionFactory connectionFactory;

    private ValkeyLinkListCache cache;
    private StringRedisTemplate redisTemplate;

    @BeforeAll
    static void startConnectionFactory() {
        RedisStandaloneConfiguration configuration =
                new RedisStandaloneConfiguration(VALKEY.getHost(), VALKEY.getMappedPort(6379));
        connectionFactory = new LettuceConnectionFactory(configuration);
        connectionFactory.afterPropertiesSet();
    }

    @AfterAll
    static void stopConnectionFactory() {
        if (connectionFactory != null) {
            connectionFactory.destroy();
        }
    }

    @BeforeEach
    void setUp() {
        redisTemplate = new StringRedisTemplate(connectionFactory);
        redisTemplate.afterPropertiesSet();
        redisTemplate.getConnectionFactory().getConnection().serverCommands().flushAll();
        cache = new ValkeyLinkListCache(redisTemplate, properties(Duration.ofMillis(250)));
    }

    @Test
    void storesListResponseAsJsonAndExpiresItByTtl() {
        cache.put(CHAT_ID, response(URL));

        String rawValue = redisTemplate.opsForValue().get("test:links:" + CHAT_ID);

        assertThat(rawValue).contains(URL);
        assertThat(cache.get(CHAT_ID)).contains(response(URL));
        await().atMost(Duration.ofSeconds(2))
                .untilAsserted(() -> assertThat(cache.get(CHAT_ID)).isEmpty());
    }

    @Test
    void clientSideCacheReturnsValueWhenValkeyEntryWasRemoved() {
        cache.put(CHAT_ID, response(URL));
        redisTemplate.delete("test:links:" + CHAT_ID);

        assertThat(cache.get(CHAT_ID)).contains(response(URL));
    }

    @Test
    void clientSideCacheEntryExpiresByConfiguredTtl() {
        cache.put(CHAT_ID, response(URL));
        redisTemplate.delete("test:links:" + CHAT_ID);

        await().atMost(Duration.ofSeconds(2))
                .untilAsserted(() -> assertThat(cache.get(CHAT_ID)).isEmpty());
    }

    @Test
    void evictRemovesValkeyAndClientSideEntries() {
        cache.put(CHAT_ID, response(URL));
        cache.evict(CHAT_ID);

        assertThat(cache.get(CHAT_ID)).isEmpty();
    }

    @Test
    void listLinksUsesCachedValueUntilSubscriptionChanges() {
        CountingLinkRepository repository = new CountingLinkRepository();
        repository.addLink(CHAT_ID, URL, List.of("java"), List.of());
        LinkService service = new LinkService(repository, cache, metrics(repository));

        assertThat(service.listLinks(CHAT_ID).size()).isEqualTo(1);
        assertThat(service.listLinks(CHAT_ID).size()).isEqualTo(1);
        assertThat(repository.getLinksCalls()).isEqualTo(1);

        service.addLink(CHAT_ID, "https://stackoverflow.com/questions/123", List.of("qa"), List.of());

        assertThat(service.listLinks(CHAT_ID).size()).isEqualTo(2);
        assertThat(repository.getLinksCalls()).isEqualTo(2);
    }

    @Test
    void removeLinkInvalidatesCachedList() {
        CountingLinkRepository repository = new CountingLinkRepository();
        repository.addLink(CHAT_ID, URL, List.of(), List.of());
        LinkService service = new LinkService(repository, cache, metrics(repository));

        assertThat(service.listLinks(CHAT_ID).size()).isEqualTo(1);
        service.removeLink(CHAT_ID, URL);

        assertThat(service.listLinks(CHAT_ID).size()).isZero();
        assertThat(repository.getLinksCalls()).isEqualTo(2);
    }

    private static LinksCacheProperties properties(Duration ttl) {
        LinksCacheProperties properties = new LinksCacheProperties();
        properties.setKeyPrefix("test:links");
        properties.setTtl(ttl);
        return properties;
    }

    private static ListLinksResponse response(String url) {
        List<LinkResponse> links = List.of(new LinkResponse(1L, url, List.of("java"), List.of()));
        return new ListLinksResponse(links, links.size());
    }

    private static ScrapperMetrics metrics(LinkRepository repository) {
        return new ScrapperMetrics(new SimpleMeterRegistry(), repository);
    }

    private static class CountingLinkRepository implements LinkRepository {
        private final Map<Long, List<Link>> linksByChat = new HashMap<>();
        private long nextId = 1;
        private int getLinksCalls;

        @Override
        public List<Link> getLinks(Long chatId) {
            getLinksCalls++;
            return List.copyOf(linksByChat.getOrDefault(chatId, List.of()));
        }

        @Override
        public Link addLink(Long chatId, String url, List<String> tags, List<String> filters) {
            Link link = new Link(nextId++, url, tags, filters, "");
            linksByChat.computeIfAbsent(chatId, ignored -> new ArrayList<>()).add(link);
            return link;
        }

        @Override
        public Set<Long> getAllChatIds() {
            return linksByChat.keySet();
        }

        @Override
        public List<TrackedLink> getTrackedLinks(int limit, int offset) {
            return List.of();
        }

        @Override
        public boolean isUrlTracked(Long chatId, String url) {
            return linksByChat.getOrDefault(chatId, List.of()).stream()
                    .anyMatch(link -> link.getUrl().equals(url));
        }

        @Override
        public Optional<Link> removeLink(Long chatId, String url) {
            List<Link> links = linksByChat.getOrDefault(chatId, new ArrayList<>());
            Optional<Link> removed =
                    links.stream().filter(link -> link.getUrl().equals(url)).findFirst();
            removed.ifPresent(links::remove);
            return removed;
        }

        @Override
        public void updateLastUpdated(Long chatId, String url, String lastUpdated) {}

        int getLinksCalls() {
            return getLinksCalls;
        }
    }
}
