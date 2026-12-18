package propertyrental.platform.media.api.dto.response;

import java.util.UUID;

public record UnitImageResponse(
        UUID id,
        UUID rentalUnitId,
        String imageUrl,
        String altText,
        Integer displayOrder
) {}