package backend.academy.linktracker.bot.client;

import java.util.List;

public record ListLinksResponse(List<LinkResponse> links, Integer size) {}
