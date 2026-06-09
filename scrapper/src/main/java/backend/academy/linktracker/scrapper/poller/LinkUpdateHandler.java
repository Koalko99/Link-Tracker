package backend.academy.linktracker.scrapper.poller;

import backend.academy.linktracker.scrapper.model.Link;

public interface LinkUpdateHandler {

    boolean supports(String url);

    PollingResult poll(Link link);
}
