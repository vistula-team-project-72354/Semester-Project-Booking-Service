package pl.vistula.booking.service;

import java.math.BigDecimal;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import pl.vistula.booking.api.dto.StatsResponse;
import pl.vistula.booking.api.dto.StatsResponse.ServiceStats;
import pl.vistula.booking.domain.BookingStatus;
import pl.vistula.booking.repository.BookingRepository;

@Service
public class BookingStatistics {

    private final BookingRepository bookings;

    public BookingStatistics(BookingRepository bookings) {
        this.bookings = bookings;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public StatsResponse summarize() {
        Map<BookingStatus, Long> byStatus = new EnumMap<>(BookingStatus.class);
        for (BookingStatus status : BookingStatus.values()) {
            byStatus.put(status, 0L);
        }

        long totalBookings = 0;
        for (BookingRepository.StatusCount count : bookings.countByStatus()) {
            byStatus.put(count.getStatus(), count.getBookings());
            totalBookings += count.getBookings();
        }

        List<ServiceStats> byService = bookings.countByService(BookingStatus.DONE).stream()
                .map(count -> new ServiceStats(count.getServiceId(), count.getServiceName(),
                        count.getBookings(), count.getCompleted()))
                .toList();

        BigDecimal completedRevenue = bookings.sumRevenueByStatus(BookingStatus.DONE)
                .orElse(BigDecimal.ZERO)
                .setScale(2);

        return new StatsResponse(totalBookings, byStatus, byService, completedRevenue);
    }
}
