package backend.academy.linktracker.scrapper.cache;

import backend.academy.linktracker.scrapper.controller.ListLinksResponse;
import java.util.Optional;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnMissingBean(LinkListCache.class)
public class NoopLinkListCache implements LinkListCache {
    @Override
    public Optional<ListLinksResponse> get(Long chatId) {
        return Optional.empty();
    }

    @Override
    public void put(Long chatId, ListLinksResponse response) {}

    @Override
    public void evict(Long chatId) {}
}
