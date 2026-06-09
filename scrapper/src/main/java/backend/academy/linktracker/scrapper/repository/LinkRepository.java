package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface LinkRepository {

    List<Link> getLinks(Long chatId);

    Link addLink(Long chatId, String url, List<String> tags, List<String> filters);

    Set<Long> getAllChatIds();

    List<TrackedLink> getTrackedLinks(int limit, int offset);

    boolean isUrlTracked(Long chatId, String url);

    Optional<Link> removeLink(Long chatId, String url);

    void updateLastUpdated(Long chatId, String url, String lastUpdated);
}
