package backend.academy.linktracker.bot.client;

import java.util.List;

public record AddLinkRequest(String link, List<String> tags, List<String> filters) {}
