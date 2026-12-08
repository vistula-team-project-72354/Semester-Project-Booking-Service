package pl.vistula.booking.api.dto;

import java.time.Instant;
import java.time.LocalDateTime;
import pl.vistula.booking.domain.Booking;
import pl.vistula.booking.domain.BookingStatus;
import pl.vistula.booking.domain.ServiceOffering;

public record BookingResponse(
        Long id,
        ServiceSummary service,
        String customerName,
        String customerPhone,
        String customerEmail,
        LocalDateTime startsAt,
        LocalDateTime endsAt,
        BookingStatus status,
        String note,
        Instant createdAt,
        Instant updatedAt) {

    /** Just enough of the service to render a booking without a second request. */
    public record ServiceSummary(Long id, String name, int durationMinutes) {

        static ServiceSummary from(ServiceOffering offering) {
            return new ServiceSummary(offering.getId(), offering.getName(), offering.getDurationMinutes());
        }
    }

    public static BookingResponse from(Booking booking) {
        return new BookingResponse(
                booking.getId(),
                ServiceSummary.from(booking.getServiceOffering()),
                booking.getCustomerName(),
                booking.getCustomerPhone(),
                booking.getCustomerEmail(),
                booking.getStartsAt(),
                booking.getEndsAt(),
                booking.getStatus(),
                booking.getNote(),
                booking.getCreatedAt(),
                booking.getUpdatedAt());
    }
}
