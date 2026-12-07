package pl.vistula.booking.api.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Free start times for one service on one day.
 *
 * <p>{@code slotStepMinutes} and the opening hours are reported back so that a
 * client - and a reviewer - can tell why a particular time is missing.
 */
public record AvailabilityResponse(
        Long serviceId,
        String serviceName,
        LocalDate date,
        int durationMinutes,
        int slotStepMinutes,
        LocalTime opensAt,
        LocalTime closesAt,
        List<LocalTime> freeSlots) {
}
