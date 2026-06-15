package backend.academy.linktracker.scrapper.client;

import java.util.List;

public class LinkUpdate {
    private Long id;
    private String url;
    private String description;
    private String author;
    private List<Long> tgChatIds;

    public LinkUpdate() {}

    public LinkUpdate(Long id, String url, String description, List<Long> tgChatIds) {
        this(id, url, description, null, tgChatIds);
    }

    public LinkUpdate(Long id, String url, String description, String author, List<Long> tgChatIds) {
        this.id = id;
        this.url = url;
        this.description = description;
        this.author = author;
        this.tgChatIds = tgChatIds;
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

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public List<Long> getTgChatIds() {
        return tgChatIds;
    }

    public void setTgChatIds(List<Long> tgChatIds) {
        this.tgChatIds = tgChatIds;
    }
}
