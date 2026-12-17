package propertyrental.platform.listing.api.dto.request;

import jakarta.validation.constraints.NotNull;
import java.util.List;

// The complete set of facilities that the rental unit should have (An empty list removes them all)
public record SetUnitFacilitiesRequest(
        @NotNull(message = "facilityIds must not be null")
        List<@NotNull(message = "facilityIds must not contain null") Long> facilityIds
) {}
