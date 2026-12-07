package pl.vistula.booking.config;

import java.time.LocalTime;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Opening hours and slot granularity, bound from {@code app.booking.*}.
 *
 * <p>Configuration rather than constants: a reviewer can shorten the working day
 * in application.properties and see availability change without touching code.
 *
 * @param opensAt          first time of day a booking may start
 * @param closesAt         a booking must END at or before this time
 * @param slotStepMinutes  distance between offered start times
 */
@ConfigurationProperties(prefix = "app.booking")
public record BookingProperties(LocalTime opensAt, LocalTime closesAt, int slotStepMinutes) {
}
