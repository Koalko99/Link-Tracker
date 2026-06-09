package backend.academy.linktracker.scrapper.model;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

public class Link {
    private static final AtomicLong IDS = new AtomicLong(1);

    private Long id;
    private String url;
    private List<String> tags;
    private List<String> filters;
    private String lastUpdated;

    public Link() {}

    public Link(String url, List<String> tags, List<String> filters) {
        this(IDS.getAndIncrement(), url, tags, filters, "");
    }

    public Link(Long id, String url, List<String> tags, List<String> filters, String lastUpdated) {
        this.id = id;
        this.url = url;
        this.tags = tags == null ? List.of() : List.copyOf(tags);
        this.filters = filters == null ? List.of() : List.copyOf(filters);
        this.lastUpdated = lastUpdated == null ? "" : lastUpdated;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags == null ? List.of() : List.copyOf(tags);
    }

    public List<String> getFilters() {
        return filters;
    }

    public void setFilters(List<String> filters) {
        this.filters = filters == null ? List.of() : List.copyOf(filters);
    }

    public String getLastUpdated() {
        return lastUpdated;
    }

    public void setLastUpdated(String lastUpdated) {
        this.lastUpdated = lastUpdated;
    }
}
