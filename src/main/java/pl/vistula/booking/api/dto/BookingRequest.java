package pl.vistula.booking.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Future;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

/**
 * Input for creating a booking.
 *
 * <p>There is deliberately no {@code endsAt} and no {@code status}: the end is
 * derived from the service duration on the server, and a new booking always
 * starts as {@code NEW}. Accepting either from the client would let a caller
 * book a 15-minute slot for a 2-hour service, or create an already-confirmed
 * booking.
 */
public record BookingRequest(

        @NotNull(message = "Choose a service.")
        Long serviceId,

        @NotBlank(message = "Enter a name.")
        @Size(max = 120, message = "Use at most 120 characters.")
        String customerName,

        @NotBlank(message = "Enter a phone number.")
        @Pattern(regexp = "^[+]?[0-9 ()-]{7,40}$",
                message = "Use 7-40 characters: digits, spaces, (), - and an optional leading +.")
        String customerPhone,

        @Email(message = "Enter a valid e-mail address.")
        @Size(max = 160, message = "Use at most 160 characters.")
        String customerEmail,

        @NotNull(message = "Pick a start time.")
        @Future(message = "Pick a time in the future.")
        LocalDateTime startsAt,

        @Size(max = 500, message = "Use at most 500 characters.")
        String note) {
}
