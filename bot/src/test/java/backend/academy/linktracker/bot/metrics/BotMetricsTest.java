package backend.academy.linktracker.bot.metrics;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

class BotMetricsTest {

    @Test
    void recordsCommandTelegramAndNotificationMetrics() {
        SimpleMeterRegistry registry = new SimpleMeterRegistry();
        BotMetrics metrics = new BotMetrics(registry);

        metrics.recordCommand("/start", System.nanoTime());
        metrics.recordTelegramUpdate();
        metrics.recordTelegramRequest();
        metrics.recordSentNotification();

        assertThat(registry.find("command_requests")
                        .tag("command", "/start")
                        .counter()
                        .count())
                .isEqualTo(1);
        assertThat(registry.find("command_duration_ms_total")
                        .tag("scope_type", "/start")
                        .summary()
                        .count())
                .isEqualTo(1);
        assertThat(registry.find("telegram_updates").counter().count()).isEqualTo(1);
        assertThat(registry.find("telegram_api_requests").counter().count()).isEqualTo(1);
        assertThat(registry.find("sent_notification").counter().count()).isEqualTo(1);
    }
}
