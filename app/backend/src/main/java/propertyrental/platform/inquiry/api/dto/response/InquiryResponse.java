package propertyrental.platform.inquiry.api.dto.response;

import java.time.Instant;
import java.util.UUID;

public record InquiryResponse(
        UUID id,
        UUID rentalUnitId,
        UUID senderId,
        Long inquiryStatusId,
        String message,
        Instant createdAt,
        Instant updatedAt
) {}
