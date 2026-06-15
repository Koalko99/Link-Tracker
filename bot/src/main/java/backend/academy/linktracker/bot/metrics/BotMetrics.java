package backend.academy.linktracker.bot.metrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

@Component
public class BotMetrics {
    private static final double[] DURATION_BUCKETS_MS = {10, 25, 50, 100, 250, 500, 1000, 2500, 5000};

    private final MeterRegistry meterRegistry;
    private final Counter sentNotifications;
    private final Counter telegramRequests;
    private final Counter telegramUpdates;

    public BotMetrics(MeterRegistry meterRegistry) {
        this.meterRegistry = meterRegistry;
        this.sentNotifications = Counter.builder("sent_notification")
                .description("Sent Telegram notifications")
                .register(meterRegistry);
        this.telegramRequests = Counter.builder("telegram_api_requests")
                .description("Requests sent to Telegram API")
                .register(meterRegistry);
        this.telegramUpdates = Counter.builder("telegram_updates")
                .description("Incoming Telegram updates handled by bot")
                .register(meterRegistry);
    }

    public void recordCommand(String command, long startedNanos) {
        Counter.builder("command_requests")
                .description("Processed bot commands")
                .tag("command", command)
                .register(meterRegistry)
                .increment();
        recordDuration("command_duration_ms_total", "scrapper_sync_api", command, startedNanos);
    }

    public void recordTelegramRequest() {
        telegramRequests.increment();
    }

    public void recordTelegramUpdate() {
        telegramUpdates.increment();
    }

    public void recordSentNotification() {
        sentNotifications.increment();
    }

    private void recordDuration(String name, String scope, String scopeType, long startedNanos) {
        DistributionSummary.builder(name)
                .description("Bot operation duration in milliseconds")
                .baseUnit("milliseconds")
                .tag("scope", scope)
                .tag("scope_type", scopeType)
                .serviceLevelObjectives(DURATION_BUCKETS_MS)
                .publishPercentileHistogram()
                .register(meterRegistry)
                .record(TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedNanos));
    }
}
