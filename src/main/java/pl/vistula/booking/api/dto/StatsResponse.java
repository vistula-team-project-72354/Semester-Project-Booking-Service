package pl.vistula.booking.api.dto;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import pl.vistula.booking.domain.BookingStatus;

/**
 * Payload of {@code GET /api/stats}.
 *
 * <p>{@code byStatus} always carries every value of {@link BookingStatus},
 * including the ones at zero. A missing key would leave the caller guessing
 * whether it means "none" or "the server did not look".
 *
 * <p>{@code completedRevenue} is a {@link BigDecimal} rather than a double,
 * because money that is summed and shown must not drift, and it is reported
 * with two decimal places even when the total is zero.
 */
public record StatsResponse(
        long totalBookings,
        Map<BookingStatus, Long> byStatus,
        List<ServiceStats> byService,
        BigDecimal completedRevenue
) {
    /**
     * One row of the per-service breakdown. {@code bookings} counts every
     * booking for the service whatever its status, {@code completed} only the
     * ones that reached {@code DONE}.
     */
    public record ServiceStats(Long serviceId, String serviceName, long bookings, long completed) {
    }
}
