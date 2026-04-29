package backend.academy.linktracker.scrapper.poller;

import backend.academy.linktracker.scrapper.client.BotGrpcSender;
import backend.academy.linktracker.scrapper.client.BotHttpSender;
import backend.academy.linktracker.scrapper.client.LinkUpdate;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class LinkUpdateNotifier {
    private final boolean useGrpc;
    private final BotGrpcSender grpcSender;
    private final BotHttpSender httpSender;

    public LinkUpdateNotifier(
            @Value("${bot.use-grpc:false}") boolean useGrpc, BotGrpcSender grpcSender, BotHttpSender httpSender) {
        this.useGrpc = useGrpc;
        this.grpcSender = grpcSender;
        this.httpSender = httpSender;
    }

    public void notifyChange(Long chatId, String url, String description) {
        if (useGrpc) {
            try {
                grpcSender.send(chatId, url, description);
                return;
            } catch (RuntimeException e) {
                log.warn("grpc_notification_failed chatId={} url={}", chatId, url, e);
            }
        }

        httpSender.send(new LinkUpdate(null, url, description, List.of(chatId)));
    }
}
