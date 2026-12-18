package propertyrental.platform.moderation.api.dto.response;

import java.time.Instant;
import java.util.UUID;

public record ListingReportResponse(
        UUID id,
        UUID reporterId,
        UUID propertyId,
        UUID rentalUnitId,
        Long reasonId,
        Long reportStatusId,
        String description,
        Instant createdAt,
        Instant updatedAt
) {}
