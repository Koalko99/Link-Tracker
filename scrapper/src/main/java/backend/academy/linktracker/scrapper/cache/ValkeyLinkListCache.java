package backend.academy.linktracker.scrapper.cache;

import backend.academy.linktracker.scrapper.controller.ListLinksResponse;
import backend.academy.linktracker.scrapper.properties.LinksCacheProperties;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Optional;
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

    public ValkeyLinkListCache(
            StringRedisTemplate redisTemplate, ObjectMapper objectMapper, LinksCacheProperties properties) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Override
    public Optional<ListLinksResponse> get(Long chatId) {
        String value = redisTemplate.opsForValue().get(key(chatId));
        if (value == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(objectMapper.readValue(value, ListLinksResponse.class));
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
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("failed to serialize links cache response", e);
        }
    }

    @Override
    public void evict(Long chatId) {
        redisTemplate.delete(key(chatId));
    }

    private String key(Long chatId) {
        return properties.getKeyPrefix() + ":" + chatId;
    }
}
