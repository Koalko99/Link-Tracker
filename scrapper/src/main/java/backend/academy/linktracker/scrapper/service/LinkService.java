package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.cache.LinkListCache;
import backend.academy.linktracker.scrapper.controller.LinkResponse;
import backend.academy.linktracker.scrapper.controller.ListLinksResponse;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class LinkService {
    private final LinkRepository linkRepository;
    private final LinkListCache linkListCache;

    public LinkService(LinkRepository linkRepository, LinkListCache linkListCache) {
        this.linkRepository = linkRepository;
        this.linkListCache = linkListCache;
    }

    public ListLinksResponse listLinks(Long chatId) {
        return linkListCache.get(chatId).orElseGet(() -> loadAndCache(chatId));
    }

    public LinkResponse addLink(Long chatId, String url, List<String> tags, List<String> filters) {
        Link link = linkRepository.addLink(chatId, url, tags, filters);
        linkListCache.evict(chatId);
        return toResponse(link);
    }

    public Optional<LinkResponse> removeLink(Long chatId, String url) {
        Optional<Link> removed = linkRepository.removeLink(chatId, url);
        removed.ifPresent(link -> linkListCache.evict(chatId));
        return removed.map(LinkService::toResponse);
    }

    public boolean isUrlTracked(Long chatId, String url) {
        return linkRepository.isUrlTracked(chatId, url);
    }

    private ListLinksResponse loadAndCache(Long chatId) {
        List<LinkResponse> links = linkRepository.getLinks(chatId).stream()
                .map(LinkService::toResponse)
                .toList();
        ListLinksResponse response = new ListLinksResponse(links, links.size());
        linkListCache.put(chatId, response);
        return response;
    }

    private static LinkResponse toResponse(Link link) {
        return new LinkResponse(link.getId(), link.getUrl(), link.getTags(), link.getFilters());
    }
}
