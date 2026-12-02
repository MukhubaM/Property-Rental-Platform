package propertyrental.platform.listing.api.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PropertyResponse(
        UUID id,
        UUID ownerId,
        Long propertyTypeId,
        Long listingStatusId,
        Long provinceId,
        Long cityId,
        Long suburbId,
        String title,
        String description,
        String streetAddress,
        String postalCode,
        BigDecimal latitude,
        BigDecimal longitude,
        Instant createdAt,
        Instant updatedAt
) {}