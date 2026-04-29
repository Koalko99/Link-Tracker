package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.model.Link;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Repository;

@Repository
public class LinkRepository {

    private final Map<Long, List<Link>> links = new ConcurrentHashMap<>();

    public List<Link> getLinks(Long chatId) {
        return links.getOrDefault(chatId, new ArrayList<>());
    }

    public Link addLink(Long chatId, String url, List<String> tags, List<String> filters) {
        Link link = new Link(url, tags, filters);
        links.computeIfAbsent(chatId, k -> Collections.synchronizedList(new ArrayList<>()))
                .add(link);
        return link;
    }

    public Set<Long> getAllChatIds() {
        return links.keySet();
    }

    public boolean isUrlTracked(Long chatId, String url) {
        if (url == null || url.isEmpty()) {
            return false;
        }

        List<Link> chatLinks = links.get(chatId);

        if (chatLinks == null) {
            return false;
        }

        return chatLinks.stream().anyMatch(link -> link.getUrl().equals(url));
    }

    public Optional<Link> removeLink(Long chatId, String url) {
        List<Link> chatLinks = links.get(chatId);
        if (chatLinks != null) {
            Optional<Link> link = chatLinks.stream()
                    .filter(value -> value.getUrl().equals(url))
                    .findFirst();
            link.ifPresent(chatLinks::remove);
            return link;
        }
        return Optional.empty();
    }

    public void updateLastUpdated(Long chatId, String url, String lastUpdated) {
        List<Link> chatLinks = links.get(chatId);
        if (chatLinks != null) {
            for (Link link : chatLinks) {
                if (link.getUrl().equals(url)) {
                    link.setLastUpdated(lastUpdated);
                    break;
                }
            }
        }
    }
}
