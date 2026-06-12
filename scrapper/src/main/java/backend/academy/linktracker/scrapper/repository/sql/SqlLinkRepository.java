package backend.academy.linktracker.scrapper.repository.sql;

import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.model.TrackedLink;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@ConditionalOnProperty(name = "app.access-type", havingValue = "SQL")
public class SqlLinkRepository implements LinkRepository {

    private final JdbcClient jdbcClient;

    public SqlLinkRepository(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public List<Link> getLinks(Long chatId) {
        return jdbcClient
                .sql("select id, url, last_updated from links where chat_id = :chatId order by id")
                .param("chatId", chatId)
                .query((rs, rowNum) -> new Link(
                        rs.getLong("id"),
                        rs.getString("url"),
                        findTags(rs.getLong("id")),
                        findFilters(rs.getLong("id")),
                        rs.getString("last_updated")))
                .list();
    }

    @Override
    @Transactional
    public Link addLink(Long chatId, String url, List<String> tags, List<String> filters) {
        Long linkId = jdbcClient
                .sql("insert into links(chat_id, url, last_updated) values (:chatId, :url, :lastUpdated) returning id")
                .param("chatId", chatId)
                .param("url", url)
                .param("lastUpdated", "")
                .query(Long.class)
                .single();
        insertValues("link_tags", "tag", linkId, tags);
        insertValues("link_filters", "filter_value", linkId, filters);
        return new Link(linkId, url, tags, filters, "");
    }

    @Override
    public Set<Long> getAllChatIds() {
        return new TreeSet<>(jdbcClient
                .sql("select distinct chat_id from links order by chat_id")
                .query(Long.class)
                .list());
    }

    @Override
    public List<TrackedLink> getTrackedLinks(int limit, int offset) {
        return jdbcClient
                .sql("select id, chat_id, url, last_updated from links order by id limit :limit offset :offset")
                .param("limit", limit)
                .param("offset", offset)
                .query((rs, rowNum) -> {
                    Long linkId = rs.getLong("id");
                    return new TrackedLink(
                            rs.getLong("chat_id"),
                            new Link(
                                    linkId,
                                    rs.getString("url"),
                                    findTags(linkId),
                                    findFilters(linkId),
                                    rs.getString("last_updated")));
                })
                .list();
    }

    @Override
    public boolean isUrlTracked(Long chatId, String url) {
        if (url == null || url.isEmpty()) {
            return false;
        }
        return jdbcClient
                        .sql("select count(*) from links where chat_id = :chatId and url = :url")
                        .param("chatId", chatId)
                        .param("url", url)
                        .query(Integer.class)
                        .single()
                > 0;
    }

    @Override
    @Transactional
    public Optional<Link> removeLink(Long chatId, String url) {
        Optional<Link> link = find(chatId, url);
        link.ifPresent(value -> {
            deleteValues("link_tags", value.getId());
            deleteValues("link_filters", value.getId());
            jdbcClient
                    .sql("delete from links where id = :id")
                    .param("id", value.getId())
                    .update();
        });
        return link;
    }

    @Override
    public void updateLastUpdated(Long chatId, String url, String lastUpdated) {
        jdbcClient
                .sql("update links set last_updated = :lastUpdated where chat_id = :chatId and url = :url")
                .param("lastUpdated", lastUpdated == null ? "" : lastUpdated)
                .param("chatId", chatId)
                .param("url", url)
                .update();
    }

    private Optional<Link> find(Long chatId, String url) {
        try {
            Link link = jdbcClient
                    .sql("select id, url, last_updated from links where chat_id = :chatId and url = :url")
                    .param("chatId", chatId)
                    .param("url", url)
                    .query((rs, rowNum) -> new Link(
                            rs.getLong("id"),
                            rs.getString("url"),
                            findTags(rs.getLong("id")),
                            findFilters(rs.getLong("id")),
                            rs.getString("last_updated")))
                    .single();
            return Optional.of(link);
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }

    private List<String> findTags(Long linkId) {
        return findValues("link_tags", "tag", linkId);
    }

    private List<String> findFilters(Long linkId) {
        return findValues("link_filters", "filter_value", linkId);
    }

    private List<String> findValues(String table, String column, Long linkId) {
        return jdbcClient
                .sql("select " + column + " from " + table + " where link_id = :linkId order by position")
                .param("linkId", linkId)
                .query(String.class)
                .list();
    }

    private void insertValues(String table, String column, Long linkId, List<String> values) {
        List<String> safeValues = values == null ? List.of() : values;
        for (int i = 0; i < safeValues.size(); i++) {
            jdbcClient
                    .sql("insert into " + table + "(link_id, position, " + column
                            + ") values (:linkId, :position, :value)")
                    .param("linkId", linkId)
                    .param("position", i)
                    .param("value", safeValues.get(i))
                    .update();
        }
    }

    private void deleteValues(String table, Long linkId) {
        jdbcClient
                .sql("delete from " + table + " where link_id = :linkId")
                .param("linkId", linkId)
                .update();
    }
}
