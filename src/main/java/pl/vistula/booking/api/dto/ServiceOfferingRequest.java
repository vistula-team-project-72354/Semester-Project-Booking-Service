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

        @NotBlank(message = "name must not be blank")
        @Size(max = 120, message = "name must be at most 120 characters")
        String name,

        @Min(value = 5, message = "durationMinutes must be at least 5")
        @Max(value = 480, message = "durationMinutes must be at most 480")
        int durationMinutes,

        @NotNull(message = "price is required")
        @DecimalMin(value = "0.00", message = "price must not be negative")
        @Digits(integer = 8, fraction = 2, message = "price must have at most 2 decimal places")
        BigDecimal price,

        @NotNull(message = "active is required")
        Boolean active) {
}
