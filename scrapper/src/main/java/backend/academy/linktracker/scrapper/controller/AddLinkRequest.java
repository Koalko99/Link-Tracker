package backend.academy.linktracker.scrapper.controller;

import java.util.List;

public record AddLinkRequest(String link, List<String> tags, List<String> filters) {}
