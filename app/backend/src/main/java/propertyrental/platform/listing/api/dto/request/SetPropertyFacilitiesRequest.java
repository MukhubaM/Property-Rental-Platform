package propertyrental.platform.listing.api.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.List;

public record SetPropertyFacilitiesRequest(
        @NotNull(message = "facilityIds must not be null")
        List<@NotNull(message = "facilityIds must not contain null") Long> facilityIds
) {}
