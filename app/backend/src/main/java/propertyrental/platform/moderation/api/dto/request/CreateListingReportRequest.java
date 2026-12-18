package propertyrental.platform.moderation.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

// Exactly one of propertyId and rentalUnitId must be given (The service checks that rule)
public record CreateListingReportRequest(

        // Until authentication exists the reporter comes from the body (we will move it to the signed-in user later, guys)
        @NotNull(message = "reporterId must not be null")
        UUID reporterId,

        UUID propertyId,

        UUID rentalUnitId,

        @NotNull(message = "reasonId must not be null")
        Long reasonId,

        @NotBlank(message = "description must not be blank")
        @Size(max = 2000, message = "description must be at most 2000 characters")
        String description
) {}
