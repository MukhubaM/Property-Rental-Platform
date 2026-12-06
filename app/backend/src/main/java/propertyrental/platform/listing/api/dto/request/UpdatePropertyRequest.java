package propertyrental.platform.listing.api.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

// The property id comes from the URL path and the owner cannot change, so neither is in the body
// PUT replaces every field below, so that listingStatusId is required
public record UpdatePropertyRequest(
        @NotNull(message = "propertyTypeId must not be null")
        Long propertyTypeId,

        @NotNull(message = "listingStatusId must not be null")
        Long listingStatusId,

        @NotNull(message = "provinceId must not be null")
        Long provinceId,

        @NotNull(message = "cityId must not be null")
        Long cityId,

        Long suburbId,

        @NotBlank(message = "title must not be blank")
        @Size(max = 200, message = "title must be at most 200 characters")
        String title,

        @NotBlank(message = "description must not be blank")
        @Size(max = 2000, message = "description must be at most 2000 characters")
        String description,

        @NotBlank(message = "streetAddress must not be blank")
        @Size(max = 255, message = "streetAddress must be at most 255 characters")
        String streetAddress,

        @NotBlank(message = "postalCode must not be blank")
        @Size(max = 10, message = "postalCode must be at most 10 characters")
        String postalCode,

        @NotNull(message = "latitude must not be null")
        @DecimalMin(value = "-90.0", message = "latitude must be between -90 and 90")
        @DecimalMax(value = "90.0", message = "latitude must be between -90 and 90")
        BigDecimal latitude,

        @NotNull(message = "longitude must not be null")
        @DecimalMin(value = "-180.0", message = "longitude must be between -180 and 180")
        @DecimalMax(value = "180.0", message = "longitude must be between -180 and 180")
        BigDecimal longitude
) {}
