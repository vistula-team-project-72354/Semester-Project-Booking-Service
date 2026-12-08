package pl.vistula.booking.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.vistula.booking.api.dto.StatsResponse;
import pl.vistula.booking.service.BookingStatistics;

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
