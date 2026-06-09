package backend.academy.linktracker.scrapper.repository.orm;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "links",
        uniqueConstraints =
                @UniqueConstraint(
                        name = "uk_links_chat_url",
                        columnNames = {"chat_id", "url"}))
public class JpaLinkEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "chat_id", nullable = false)
    private Long chatId;

    @Column(nullable = false)
    private String url;

    @Column(name = "last_updated", nullable = false)
    private String lastUpdated = "";

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "link_tags", joinColumns = @JoinColumn(name = "link_id"))
    @OrderColumn(name = "position")
    @Column(name = "tag", nullable = false)
    private List<String> tags = new ArrayList<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "link_filters", joinColumns = @JoinColumn(name = "link_id"))
    @OrderColumn(name = "position")
    @Column(name = "filter_value", nullable = false)
    private List<String> filters = new ArrayList<>();

    public JpaLinkEntity() {}

    public JpaLinkEntity(Long chatId, String url, List<String> tags, List<String> filters) {
        this.chatId = chatId;
        this.url = url;
        this.lastUpdated = "";
        this.tags = tags == null ? List.of() : List.copyOf(tags);
        this.filters = filters == null ? List.of() : List.copyOf(filters);
    }

    public Long id() {
        return id;
    }

    public Long chatId() {
        return chatId;
    }

    public String url() {
        return url;
    }

    public String lastUpdated() {
        return lastUpdated;
    }

    public void lastUpdated(String lastUpdated) {
        this.lastUpdated = lastUpdated == null ? "" : lastUpdated;
    }

    public List<String> tags() {
        return tags;
    }

    public List<String> filters() {
        return filters;
    }
}
