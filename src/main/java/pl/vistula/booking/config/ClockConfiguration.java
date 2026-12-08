package pl.vistula.booking.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The application reads "now" from an injected {@link Clock} rather than from
 * {@code LocalDateTime.now()}, so that a test can freeze time and assert that
 * slots in the past are not offered.
 */
@Configuration
public class ClockConfiguration {

    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
