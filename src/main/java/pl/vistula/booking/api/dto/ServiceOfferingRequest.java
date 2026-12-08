package pl.vistula.booking.api.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/**
 * Input for creating or replacing a service.
 *
 * <p>A request DTO is used instead of the entity so that a client cannot send
 * its own {@code id} or {@code createdAt}, and so the validation rules sit next
 * to the API rather than inside the persistence model.
 *
 * <p>{@code active} is required on purpose: PUT replaces the whole resource, and
 * a silent default would quietly deactivate or reactivate a service.
 */
public record ServiceOfferingRequest(

        @NotBlank(message = "Enter a name.")
        @Size(max = 120, message = "Use at most 120 characters.")
        String name,

        @Min(value = 5, message = "Use at least 5 minutes.")
        @Max(value = 480, message = "Use at most 480 minutes.")
        int durationMinutes,

        @NotNull(message = "Enter a price.")
        @DecimalMin(value = "0.00", message = "Use a price of 0.00 or more.")
        @Digits(integer = 8, fraction = 2, message = "Use at most 2 decimal places.")
        BigDecimal price,

        @NotNull(message = "State whether the service is active.")
        Boolean active) {
}
