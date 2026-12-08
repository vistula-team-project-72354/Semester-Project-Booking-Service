package pl.vistula.booking.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.vistula.booking.api.dto.StatsResponse;
import pl.vistula.booking.service.BookingStatistics;

/**
 * Read-only summary of the bookings in the system.
 *
 * <p>Takes no parameters on purpose. Filtering by date or by service would
 * duplicate what {@code /api/bookings} already does with its own filters, and
 * the caller can count what it gets back. This endpoint exists for the figures
 * a list cannot give cheaply: totals, per-status counts and revenue.
 */
@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final BookingStatistics statistics;

    public StatsController(BookingStatistics statistics) {
        this.statistics = statistics;
    }

    @GetMapping
    public StatsResponse get() {
        return statistics.summarize();
    }
}
