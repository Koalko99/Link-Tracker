package backend.academy.linktracker.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

@SpringBootTest
@Testcontainers(disabledWithoutDocker = true)
class RawLinkUpdateKafkaIntegrationTest {
    private static final String RAW_TOPIC = "ai-agent-raw-updates-test";
    private static final String PROCESSED_TOPIC = "ai-agent-processed-updates-test";

    @Container
    static final KafkaContainer KAFKA = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.6.1"));

    @DynamicPropertySource
    static void kafkaProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
        registry.add("app.kafka.raw-updates-topic", () -> RAW_TOPIC);
        registry.add("app.kafka.processed-updates-topic", () -> PROCESSED_TOPIC);
        registry.add("ai-agent.filtering.stop-words", () -> "spam,ads,promo");
        registry.add("ai-agent.filtering.excluded-authors", () -> "bot-user");
        registry.add("ai-agent.filtering.min-length", () -> "20");
        registry.add("ai-agent.summarization.threshold", () -> "200");
        registry.add("ai-agent.prioritization.high-keywords", () -> "critical,urgent,security");
        registry.add("ai-agent.prioritization.low-keywords", () -> "minor,typo,docs");
        registry.add("ai-agent.grouping.window-ms", () -> "100");
    }

    @Test
    void receivesAndProcessesValidRawUpdate() {
        sendRaw("""
                {"id":123,"url":"https://github.com/acme/app","description":"Critical update with enough content","author":"alice","tgChatIds":[111]}
                """);

        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(consumerProperties())) {
            consumer.subscribe(List.of(PROCESSED_TOPIC));

            await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
                String message = pollMessageContaining(consumer, "\"id\":123");
                assertThat(message)
                        .contains("\"id\":123")
                        .contains("\"description\":\"Critical update with enough content\"")
                        .contains("\"tgChatIds\":[111]")
                        .contains("\"priority\":\"HIGH\"");
            });
        }
    }

    @Test
    void filteredRawUpdateIsNotPublished() {
        sendRaw("""
                {"id":125,"url":"https://github.com/acme/app","description":"This spam update has enough content","author":"alice","tgChatIds":[444]}
                """);

        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(consumerProperties())) {
            consumer.subscribe(List.of(PROCESSED_TOPIC));

            await().during(Duration.ofMillis(500)).atMost(Duration.ofSeconds(2)).untilAsserted(() -> assertThat(
                            pollMessages(consumer))
                    .noneMatch(message -> message.contains("\"id\":125")));
        }
    }

    @Test
    void invalidRawUpdateDoesNotStopListener() {
        sendRaw("{\"id\":");
        sendRaw("""
                {"id":124,"url":"https://github.com/acme/app","description":"Another valid update with enough content","author":"alice","tgChatIds":[333]}
                """);

        try (KafkaConsumer<String, String> consumer = new KafkaConsumer<>(consumerProperties())) {
            consumer.subscribe(List.of(PROCESSED_TOPIC));

            await().atMost(Duration.ofSeconds(20)).untilAsserted(() -> {
                String message = pollMessageContaining(consumer, "\"id\":124");
                assertThat(message)
                        .contains("\"id\":124")
                        .contains("\"tgChatIds\":[333]")
                        .contains("\"priority\":\"MEDIUM\"");
            });
        }
    }

    private static String pollMessageContaining(KafkaConsumer<String, String> consumer, String marker) {
        List<String> messages = pollMessages(consumer);
        assertThat(messages).isNotEmpty();
        return messages.stream()
                .filter(message -> message.contains(marker))
                .findFirst()
                .orElse(messages.getFirst());
    }

    private static List<String> pollMessages(KafkaConsumer<String, String> consumer) {
        ConsumerRecords<String, String> records = consumer.poll(Duration.ofMillis(500));
        List<String> messages = new ArrayList<>();
        for (var record : records.records(PROCESSED_TOPIC)) {
            messages.add(record.value());
        }
        return messages;
    }

    private static Properties consumerProperties() {
        Properties properties = new Properties();
        properties.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
        properties.put(ConsumerConfig.GROUP_ID_CONFIG, "ai-agent-kafka-integration-test-" + System.nanoTime());
        properties.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        properties.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        properties.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        return properties;
    }

    private static void sendRaw(String payload) {
        KafkaTemplate<String, String> template =
                new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(producerProperties()));
        template.send(RAW_TOPIC, "test", payload).join();
        template.flush();
    }

    private static Map<String, Object> producerProperties() {
        return Map.of(
                ProducerConfig.BOOTSTRAP_SERVERS_CONFIG,
                KAFKA.getBootstrapServers(),
                ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class,
                ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG,
                StringSerializer.class);
    }
}
