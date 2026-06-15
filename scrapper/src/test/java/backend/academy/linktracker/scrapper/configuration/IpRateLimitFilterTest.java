package backend.academy.linktracker.scrapper.configuration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import backend.academy.linktracker.scrapper.properties.RateLimiterProperties;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

class IpRateLimitFilterTest {

    @Test
    void returnsTooManyRequestsWhenIpLimitIsExceeded() throws Exception {
        RateLimiterProperties properties = new RateLimiterProperties();
        properties.setLimitForPeriod(1);
        properties.setLimitRefreshPeriod(Duration.ofMinutes(1));
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new TestController())
                .addFilters(new IpRateLimitFilter(properties))
                .build();

        mockMvc.perform(get("/test").header("X-Forwarded-For", "192.0.2.10")).andExpect(status().isOk());
        mockMvc.perform(get("/test").header("X-Forwarded-For", "192.0.2.10")).andExpect(status().isTooManyRequests());
        mockMvc.perform(get("/test").header("X-Forwarded-For", "192.0.2.11")).andExpect(status().isOk());
    }

    @RestController
    private static class TestController {
        @GetMapping("/test")
        String ok() {
            return "ok";
        }
    }
}
