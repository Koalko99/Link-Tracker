package backend.academy.linktracker.scrapper.properties;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@ConfigurationProperties(prefix = "app.cache.links")
@Validated
@Getter
@Setter
public class LinksCacheProperties {
    private boolean enabled = true;

    @NotNull
    private Duration ttl = Duration.ofMinutes(5);

    @NotBlank
    private String keyPrefix = "link-tracker:scrapper:links";

    private boolean clientSideEnabled = true;
}
