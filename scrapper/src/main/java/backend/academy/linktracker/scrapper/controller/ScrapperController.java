package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.scrapper.model.Link;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.repository.LinkRepository;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ScrapperController {
    private final ChatRepository chatRepo;
    private final LinkRepository linkRepo;

    public ScrapperController(ChatRepository chatRepo, LinkRepository linkRepo) {
        this.chatRepo = chatRepo;
        this.linkRepo = linkRepo;
    }

    @PostMapping("/tg-chat/{id}")
    public ResponseEntity<?> registerChat(@PathVariable Long id) {
        if (id == null || id <= 0) {
            return error("Некорректный id чата", HttpStatus.BAD_REQUEST);
        }
        if (chatRepo.find(id) != null) {
            return error("Чат уже существует", HttpStatus.CONFLICT);
        }
        chatRepo.upsert(id);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/tg-chat/{id}")
    public ResponseEntity<?> deleteChat(@PathVariable Long id) {
        if (chatRepo.delete(id) == null) {
            return error("Чат не существует", HttpStatus.NOT_FOUND);
        }
        return ResponseEntity.ok().build();
    }

    @GetMapping("/links")
    public ResponseEntity<?> listLinks(@RequestHeader("Tg-Chat-Id") Long chatId) {
        if (chatRepo.find(chatId) == null) {
            return error("Чат не существует", HttpStatus.NOT_FOUND);
        }

        List<LinkResponse> links = linkRepo.getLinks(chatId).stream()
                .map(ScrapperController::toResponse)
                .toList();
        return ResponseEntity.ok(new ListLinksResponse(links, links.size()));
    }

    @PostMapping("/links")
    public ResponseEntity<?> addLink(@RequestHeader("Tg-Chat-Id") Long chatId, @RequestBody AddLinkRequest request) {
        if (chatRepo.find(chatId) == null) {
            return error("Чат не существует", HttpStatus.NOT_FOUND);
        }
        if (request == null || !isValidUrl(request.link())) {
            return error("Некорректная ссылка", HttpStatus.BAD_REQUEST);
        }
        if (linkRepo.isUrlTracked(chatId, request.link())) {
            return error("Ссылка уже отслеживается", HttpStatus.CONFLICT);
        }

        Link link = linkRepo.addLink(chatId, request.link(), request.tags(), request.filters());
        return ResponseEntity.ok(toResponse(link));
    }

    @DeleteMapping("/links")
    public ResponseEntity<?> removeLink(
            @RequestHeader("Tg-Chat-Id") Long chatId, @RequestBody RemoveLinkRequest request) {
        if (chatRepo.find(chatId) == null) {
            return error("Чат не существует", HttpStatus.NOT_FOUND);
        }
        if (request == null || !isValidUrl(request.link())) {
            return error("Некорректная ссылка", HttpStatus.BAD_REQUEST);
        }

        return linkRepo.removeLink(chatId, request.link())
                .<ResponseEntity<?>>map(link -> ResponseEntity.ok(toResponse(link)))
                .orElseGet(() -> error("Ссылка не найдена", HttpStatus.NOT_FOUND));
    }

    private static LinkResponse toResponse(Link link) {
        return new LinkResponse(link.getId(), link.getUrl(), link.getTags(), link.getFilters());
    }

    private static ResponseEntity<ApiErrorResponse> error(String description, HttpStatus status) {
        return ResponseEntity.status(status).body(ApiErrorResponse.of(description, status.value()));
    }

    private static boolean isValidUrl(String url) {
        if (url == null) {
            return false;
        }

        try {
            URI uri = new URI(url);
            return uri.getScheme() != null && uri.getHost() != null;
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
