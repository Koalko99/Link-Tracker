package backend.academy.linktracker.scrapper.controller;

import backend.academy.linktracker.scrapper.metrics.ScrapperMetrics;
import backend.academy.linktracker.scrapper.repository.ChatRepository;
import backend.academy.linktracker.scrapper.service.LinkService;
import java.net.URI;
import java.net.URISyntaxException;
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
    private final LinkService linkService;
    private final ScrapperMetrics metrics;

    public ScrapperController(ChatRepository chatRepo, LinkService linkService, ScrapperMetrics metrics) {
        this.chatRepo = chatRepo;
        this.linkService = linkService;
        this.metrics = metrics;
    }

    @PostMapping("/tg-chat/{id}")
    public ResponseEntity<?> registerChat(@PathVariable Long id) {
        metrics.recordApiRequest("bot");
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
        metrics.recordApiRequest("bot");
        if (chatRepo.delete(id) == null) {
            return error("Чат не существует", HttpStatus.NOT_FOUND);
        }
        return ResponseEntity.ok().build();
    }

    @GetMapping("/links")
    public ResponseEntity<?> listLinks(@RequestHeader("Tg-Chat-Id") Long chatId) {
        metrics.recordApiRequest("bot");
        if (chatRepo.find(chatId) == null) {
            return error("Чат не существует", HttpStatus.NOT_FOUND);
        }

        return ResponseEntity.ok(linkService.listLinks(chatId));
    }

    @PostMapping("/links")
    public ResponseEntity<?> addLink(@RequestHeader("Tg-Chat-Id") Long chatId, @RequestBody AddLinkRequest request) {
        metrics.recordApiRequest("bot");
        if (chatRepo.find(chatId) == null) {
            return error("Чат не существует", HttpStatus.NOT_FOUND);
        }
        if (request == null || !isValidUrl(request.link())) {
            return error("Некорректная ссылка", HttpStatus.BAD_REQUEST);
        }
        if (linkService.isUrlTracked(chatId, request.link())) {
            return error("Ссылка уже отслеживается", HttpStatus.CONFLICT);
        }

        return ResponseEntity.ok(linkService.addLink(chatId, request.link(), request.tags(), request.filters()));
    }

    @DeleteMapping("/links")
    public ResponseEntity<?> removeLink(
            @RequestHeader("Tg-Chat-Id") Long chatId, @RequestBody RemoveLinkRequest request) {
        metrics.recordApiRequest("bot");
        if (chatRepo.find(chatId) == null) {
            return error("Чат не существует", HttpStatus.NOT_FOUND);
        }
        if (request == null || !isValidUrl(request.link())) {
            return error("Некорректная ссылка", HttpStatus.BAD_REQUEST);
        }

        return linkService
                .removeLink(chatId, request.link())
                .<ResponseEntity<?>>map(ResponseEntity::ok)
                .orElseGet(() -> error("Ссылка не найдена", HttpStatus.NOT_FOUND));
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
