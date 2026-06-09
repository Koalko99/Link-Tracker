package backend.academy.linktracker.scrapper.repository;

import backend.academy.linktracker.scrapper.model.Chat;

public interface ChatRepository {

    Chat upsert(Long chatId);

    Chat find(Long chatId);

    Chat delete(Long chatId);
}
