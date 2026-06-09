package backend.academy.linktracker.bot.services;

import backend.academy.linktracker.bot.client.LinkUpdate;
import backend.academy.linktracker.bot.configuration.GrpcProperties;
import backend.academy.linktracker.grpc.BotServiceGrpc;
import backend.academy.linktracker.grpc.LinkUpdateRequest;
import com.google.protobuf.Empty;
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
    private final LinkUpdateDeliveryService deliveryService;
    private final GrpcProperties properties;
    private Server server;

    public BotGrpcServer(LinkUpdateDeliveryService deliveryService, GrpcProperties properties) {
        this.deliveryService = deliveryService;
        this.properties = properties;
    }

    @PostConstruct
    public void start() throws IOException {
        server = NettyServerBuilder.forPort(properties.getPort())
                .addService(new BotGrpcService(deliveryService))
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
        private final LinkUpdateDeliveryService deliveryService;

        BotGrpcService(LinkUpdateDeliveryService deliveryService) {
            this.deliveryService = deliveryService;
        }

        @Override
        public void sendUpdate(LinkUpdateRequest request, StreamObserver<Empty> responseObserver) {
            deliveryService.deliver(new LinkUpdate(
                    request.getId(),
                    request.getUrl(),
                    request.getDescription(),
                    request.getTgChatIdsList()));
            responseObserver.onNext(Empty.getDefaultInstance());
            responseObserver.onCompleted();
        }
    }
}
