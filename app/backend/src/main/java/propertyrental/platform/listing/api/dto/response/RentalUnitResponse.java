package propertyrental.platform.listing.api.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record RentalUnitResponse(
        UUID id,
        UUID propertyId,
        Long unitTypeId,
        Long availabilityStatusId,
        String name,
        String description,
        BigDecimal monthlyRent,
        LocalDate availableFrom,
        @JsonProperty("isFurnished") boolean isFurnished,
        Instant createdAt,
        Instant updatedAt
) {}