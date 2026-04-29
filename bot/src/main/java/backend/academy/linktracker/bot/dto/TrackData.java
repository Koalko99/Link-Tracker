package backend.academy.linktracker.bot.dto;

import java.util.List;

public record TrackData (String url, List<String> tags) {}
