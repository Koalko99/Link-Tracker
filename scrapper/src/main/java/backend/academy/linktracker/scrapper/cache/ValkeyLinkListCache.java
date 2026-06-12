package backend.academy.linktracker.scrapper.cache;

import backend.academy.linktracker.scrapper.controller.ListLinksResponse;
import backend.academy.linktracker.scrapper.properties.LinksCacheProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.cache.links.enabled", havingValue = "true", matchIfMissing = true)
public class ValkeyLinkListCache implements LinkListCache {
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final LinksCacheProperties properties;
    private final Map<Long, ClientEntry> clientCache = new ConcurrentHashMap<>();

    public ValkeyLinkListCache(StringRedisTemplate redisTemplate, LinksCacheProperties properties) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = JsonMapper.builder().findAndAddModules().build();
        this.properties = properties;
    }

    @Override
    public Optional<ListLinksResponse> get(Long chatId) {
        Optional<ListLinksResponse> localResponse = getFromClientCache(chatId);
        if (localResponse.isPresent()) {
            return localResponse;
        }

        String value = redisTemplate.opsForValue().get(key(chatId));
        if (value == null) {
            return Optional.empty();
        }
        try {
            ListLinksResponse response = objectMapper.readValue(value, ListLinksResponse.class);
            putToClientCache(chatId, response);
            return Optional.of(response);
        } catch (JsonProcessingException e) {
            log.warn("links_cache_deserialization_failed chatId={}", chatId, e);
            evict(chatId);
            return Optional.empty();
        }
    }

    @Override
    public void put(Long chatId, ListLinksResponse response) {
        try {
            redisTemplate
                    .opsForValue()
                    .set(key(chatId), objectMapper.writeValueAsString(response), properties.getTtl());
            putToClientCache(chatId, response);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("failed to serialize links cache response", e);
        }
    }

    @Override
    public void evict(Long chatId) {
        clientCache.remove(chatId);
        redisTemplate.delete(key(chatId));
    }

    private String key(Long chatId) {
        return properties.getKeyPrefix() + ":" + chatId;
    }

    private Optional<ListLinksResponse> getFromClientCache(Long chatId) {
        if (!properties.isClientSideEnabled()) {
            return Optional.empty();
        }

        ClientEntry entry = clientCache.get(chatId);
        if (entry == null) {
            return Optional.empty();
        }
        if (entry.expiresAt().isBefore(Instant.now())) {
            clientCache.remove(chatId, entry);
            return Optional.empty();
        }
        return Optional.of(entry.response());
    }

    private void putToClientCache(Long chatId, ListLinksResponse response) {
        if (properties.isClientSideEnabled()) {
            clientCache.put(chatId, new ClientEntry(response, Instant.now().plus(properties.getTtl())));
        }
    }

    private record ClientEntry(ListLinksResponse response, Instant expiresAt) {}
}
