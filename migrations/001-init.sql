create table if not exists chats (
    id bigint primary key
);

create table if not exists links (
    id bigserial primary key,
    chat_id bigint not null references chats(id) on delete cascade,
    url text not null,
    last_updated text not null default '',
    constraint uk_links_chat_url unique (chat_id, url)
);

create table if not exists link_tags (
    link_id bigint not null references links(id) on delete cascade,
    position integer not null,
    tag text not null,
    primary key (link_id, position)
);

create table if not exists link_filters (
    link_id bigint not null references links(id) on delete cascade,
    position integer not null,
    filter_value text not null,
    primary key (link_id, position)
);

create index if not exists idx_links_chat_id on links(chat_id);
create index if not exists idx_links_url on links(url);
create index if not exists idx_link_tags_tag on link_tags(tag);
