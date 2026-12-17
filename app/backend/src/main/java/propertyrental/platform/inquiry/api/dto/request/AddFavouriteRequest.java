package propertyrental.platform.inquiry.api.dto.request;

import jakarta.validation.constraints.NotNull;

import java.util.UUID;

public record AddFavouriteRequest(
        @NotNull(message = "rentalUnitId must not be null")
        UUID rentalUnitId
) {}
