package pl.vistula.booking.api.dto;

import java.math.BigDecimal;
import java.time.Instant;
import pl.vistula.booking.domain.ServiceOffering;

public record ServiceOfferingResponse(
        Long id,
        String name,
        int durationMinutes,
        BigDecimal price,
        boolean active,
        Instant createdAt) {

    public static ServiceOfferingResponse from(ServiceOffering offering) {
        return new ServiceOfferingResponse(
                offering.getId(),
                offering.getName(),
                offering.getDurationMinutes(),
                offering.getPrice(),
                offering.isActive(),
                offering.getCreatedAt());
    }
}
