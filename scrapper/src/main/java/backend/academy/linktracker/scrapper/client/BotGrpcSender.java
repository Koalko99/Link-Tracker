package backend.academy.linktracker.scrapper.client;

import backend.academy.linktracker.grpc.BotServiceGrpc;
import backend.academy.linktracker.grpc.LinkUpdateRequest;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class BotGrpcSender {
    private final ManagedChannel channel;
    private final BotServiceGrpc.BotServiceBlockingStub stub;

    public BotGrpcSender(@Value("${bot.grpc.address:localhost:9090}") String address) {
        this.channel = ManagedChannelBuilder.forTarget(address).usePlaintext().build();
        this.stub = BotServiceGrpc.newBlockingStub(channel);
    }

    public void send(Long chatId, String url, String description) {
        LinkUpdateRequest request = LinkUpdateRequest.newBuilder()
                .setId(0)
                .setUrl(url)
                .setDescription(description == null ? "" : description)
                .addTgChatIds(chatId)
                .build();

        stub.sendUpdate(request);
    }

    @PreDestroy
    public void close() {
        channel.shutdown();
    }
}
