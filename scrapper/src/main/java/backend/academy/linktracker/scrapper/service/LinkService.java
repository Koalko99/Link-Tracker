package backend.academy.linktracker.scrapper.service;

import backend.academy.linktracker.scrapper.cache.LinkListCache;
import backend.academy.linktracker.scrapper.controller.LinkResponse;
import backend.academy.linktracker.scrapper.controller.ListLinksResponse;
import backend.academy.linktracker.scrapper.metrics.ScrapperMetrics;
import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
public class LinkService {
    private final LinkRepository linkRepository;
    private final LinkListCache linkListCache;
    private final ScrapperMetrics metrics;

    public LinkService(LinkRepository linkRepository, LinkListCache linkListCache, ScrapperMetrics metrics) {
        this.linkRepository = linkRepository;
        this.linkListCache = linkListCache;
        this.metrics = metrics;
    }

    public ListLinksResponse listLinks(Long chatId) {
        return linkListCache.get(chatId).orElseGet(() -> loadAndCache(chatId));
    }

    public LinkResponse addLink(Long chatId, String url, List<String> tags, List<String> filters) {
        long startedNanos = System.nanoTime();
        Link link;
        try {
            link = linkRepository.addLink(chatId, url, tags, filters);
        } finally {
            metrics.recordDuration("database", "links", startedNanos);
        }
        linkListCache.evict(chatId);
        return toResponse(link);
    }

    public Optional<LinkResponse> removeLink(Long chatId, String url) {
        long startedNanos = System.nanoTime();
        Optional<Link> removed;
        try {
            removed = linkRepository.removeLink(chatId, url);
        } finally {
            metrics.recordDuration("database", "links", startedNanos);
        }
        removed.ifPresent(link -> linkListCache.evict(chatId));
        return removed.map(LinkService::toResponse);
    }

    public boolean isUrlTracked(Long chatId, String url) {
        long startedNanos = System.nanoTime();
        try {
            return linkRepository.isUrlTracked(chatId, url);
        } finally {
            metrics.recordDuration("database", "links", startedNanos);
        }
    }

    private ListLinksResponse loadAndCache(Long chatId) {
        long startedNanos = System.nanoTime();
        List<LinkResponse> links;
        try {
            links = linkRepository.getLinks(chatId).stream()
                    .map(LinkService::toResponse)
                    .toList();
        } finally {
            metrics.recordDuration("database", "links", startedNanos);
        }
        ListLinksResponse response = new ListLinksResponse(links, links.size());
        linkListCache.put(chatId, response);
        return response;
    }

    private static LinkResponse toResponse(Link link) {
        return new LinkResponse(link.getId(), link.getUrl(), link.getTags(), link.getFilters());
    }
}
