package backend.academy.linktracker.bot.services;

import backend.academy.linktracker.bot.configuration.GrpcProperties;
import backend.academy.linktracker.grpc.BotServiceGrpc;
import backend.academy.linktracker.grpc.LinkUpdateRequest;
import com.google.protobuf.Empty;
import com.pengrad.telegrambot.TelegramBot;
import com.pengrad.telegrambot.request.SendMessage;
import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;
import io.grpc.stub.StreamObserver;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@Profile("!test")
public class BotGrpcServer {
    private final TelegramBot telegramBot;
    private final GrpcProperties properties;
    private Server server;

    public BotGrpcServer(TelegramBot telegramBot, GrpcProperties properties) {
        this.telegramBot = telegramBot;
        this.properties = properties;
    }

    @PostConstruct
    public void start() throws IOException {
        server = NettyServerBuilder.forPort(properties.getPort())
                .addService(new BotGrpcService(telegramBot))
                .build()
                .start();
        log.info("bot_grpc_server_started port={}", properties.getPort());
    }

    @PreDestroy
    public void stop() {
        if (server != null) {
            server.shutdown();
            log.info("bot_grpc_server_stopped port={}", properties.getPort());
        }
    }

    private static class BotGrpcService extends BotServiceGrpc.BotServiceImplBase {
        private final TelegramBot telegramBot;

        BotGrpcService(TelegramBot telegramBot) {
            this.telegramBot = telegramBot;
        }

        @Override
        public void sendUpdate(LinkUpdateRequest request, StreamObserver<Empty> responseObserver) {
            String description = request.getDescription().isBlank()
                    ? "Обнаружено обновление по ссылке"
                    : request.getDescription();
            String message = description + ": " + request.getUrl();

            for (Long chatId : request.getTgChatIdsList()) {
                telegramBot.execute(new SendMessage(chatId, message));
            }

            responseObserver.onNext(Empty.getDefaultInstance());
            responseObserver.onCompleted();
        }
    }
}
