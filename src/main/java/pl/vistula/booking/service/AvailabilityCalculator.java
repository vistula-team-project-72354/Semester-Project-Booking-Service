package pl.vistula.booking.service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.vistula.booking.api.dto.AvailabilityResponse;
import pl.vistula.booking.config.BookingProperties;
import pl.vistula.booking.domain.Booking;
import pl.vistula.booking.domain.ServiceOffering;
import pl.vistula.booking.repository.BookingRepository;

/** Works out which start times are still free for one service on one day. */
@Service
@Transactional(readOnly = true)
public class AvailabilityCalculator {

    private static final int MINUTES_PER_DAY = 24 * 60;

    private final BookingRepository bookings;
    private final ServiceCatalog catalog;
    private final BookingProperties properties;
    private final Clock clock;

    public AvailabilityCalculator(BookingRepository bookings,
                                  ServiceCatalog catalog,
                                  BookingProperties properties,
                                  Clock clock) {
        if (properties.slotStepMinutes() <= 0) {
            throw new IllegalArgumentException("app.booking.slot-step-minutes must be positive");
        }
        this.bookings = bookings;
        this.catalog = catalog;
        this.properties = properties;
        this.clock = clock;
    }

    public AvailabilityResponse forDate(Long serviceId, LocalDate date) {
        ServiceOffering offering = catalog.get(serviceId);
        int duration = offering.getDurationMinutes();

        // The window reaches one day back on purpose: a long booking that began
        // the previous evening can still run into the morning being asked about,
        // and filtering only by "starts on this date" would miss it.
        List<Booking> occupying = bookings
                .findByServiceOfferingIdAndStatusInAndStartsAtBetweenOrderByStartsAtAsc(
                        serviceId,
                        BookingService.OCCUPYING,
                        date.minusDays(1).atStartOfDay(),
                        date.plusDays(1).atTime(LocalTime.MAX));

        LocalDateTime now = LocalDateTime.now(clock);
        List<LocalTime> freeSlots = new ArrayList<>();

        // Counted in minutes from midnight rather than by adding to a LocalTime:
        // LocalTime arithmetic wraps around midnight, which would both accept
        // slots that run past closing and make this loop never finish.
        int opens = minuteOfDay(properties.opensAt());
        int closes = minuteOfDay(properties.closesAt());

        for (int minute = opens; minute + duration <= closes; minute += properties.slotStepMinutes()) {
            LocalTime candidate = LocalTime.ofSecondOfDay(minute * 60L);
            LocalDateTime start = date.atTime(candidate);
            LocalDateTime end = start.plusMinutes(duration);

            if (start.isAfter(now) && isClear(start, end, occupying)) {
                freeSlots.add(candidate);
            }
        }

        return new AvailabilityResponse(
                offering.getId(),
                offering.getName(),
                date,
                duration,
                properties.slotStepMinutes(),
                properties.opensAt(),
                properties.closesAt(),
                freeSlots);
    }

    /** Half-open overlap test, the same rule the database query uses. */
    private boolean isClear(LocalDateTime start, LocalDateTime end, List<Booking> occupying) {
        return occupying.stream().noneMatch(
                booking -> start.isBefore(booking.getEndsAt()) && end.isAfter(booking.getStartsAt()));
    }

    private int minuteOfDay(LocalTime time) {
        int minute = time.toSecondOfDay() / 60;
        return Math.min(minute, MINUTES_PER_DAY);
    }
}
