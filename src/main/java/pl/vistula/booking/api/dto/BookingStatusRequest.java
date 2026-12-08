package pl.vistula.booking.api.dto;

import jakarta.validation.constraints.NotNull;
import pl.vistula.booking.domain.BookingStatus;

/** Input for {@code PUT /api/bookings/{id}/status}. */
public record BookingStatusRequest(
        @NotNull(message = "status is required") BookingStatus status) {
}
