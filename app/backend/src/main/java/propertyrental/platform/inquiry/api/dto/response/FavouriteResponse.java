package propertyrental.platform.inquiry.api.dto.response;

import java.time.Instant;
import java.util.UUID;

public record FavouriteResponse(
        UUID userId,
        UUID rentalUnitId,
        Instant createdAt
) {}
