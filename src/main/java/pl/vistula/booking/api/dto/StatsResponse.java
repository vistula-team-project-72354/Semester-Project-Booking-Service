package pl.vistula.booking.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import pl.vistula.booking.domain.BookingStatus;

public record StatsResponse(
        long totalBookings,
        Map<BookingStatus, Long> byStatus,
        List<ServiceStats> byService,
        BigDecimal completedRevenue
) {
    public record ServiceStats(Long serviceId, String serviceName, long bookings, long completed) {
    }
}
