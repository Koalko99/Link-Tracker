package backend.academy.linktracker.bot;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.stubFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlMatching;
import static com.github.tomakehurst.wiremock.client.WireMock.verify;
import static org.awaitility.Awaitility.await;

import backend.academy.linktracker.bot.client.LinkUpdate;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import org.wiremock.spring.EnableWireMock;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@EnableWireMock
@Testcontainers(disabledWithoutDocker = true)
class KafkaLinkUpdateIntegrationTest {
    private static final String UPDATES_TOPIC = "test-link-updates";

    @Container
    static final KafkaContainer KAFKA =
            new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.6.1"));

    @Autowired
    KafkaTemplate<String, LinkUpdate> kafkaTemplate;

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        registry.add("app.notification.transport", () -> "KAFKA");
        registry.add("app.kafka.updates-topic", () -> UPDATES_TOPIC);
        registry.add("app.kafka.dlq-topic", () -> "test-link-updates-dlq");
        registry.add("app.kafka.retry-attempts", () -> "1");
    }

    @Test
    void kafkaUpdateIsDeliveredToTelegramApi() throws Exception {
        stubFor(post(urlMatching("/bot[^/]+/sendMessage"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withBody("{\"ok\":true,\"result\":{\"message_id\":1}}")));

        kafkaTemplate
                .send(
                        UPDATES_TOPIC,
                        "https://github.com/acme/app",
                        new LinkUpdate(
                                1L,
                                "https://github.com/acme/app",
                                "Kafka update",
                                List.of(123L)))
                .get();

        await().atMost(Duration.ofSeconds(20))
                .untilAsserted(() -> verify(postRequestedFor(urlMatching("/bot[^/]+/sendMessage"))
                        .withRequestBody(containing("123"))
                        .withRequestBody(containing("Kafka"))));
    }
}
