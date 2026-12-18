package propertyrental.platform.listing.api.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

// The unit id comes from the URL path and the property cannot change. PUT replaces every field below
public record UpdateRentalUnitRequest(
        @NotNull(message = "unitTypeId must not be null")
        Long unitTypeId,

        @NotNull(message = "availabilityStatusId must not be null")
        Long availabilityStatusId,

        @NotBlank(message = "name must not be blank")
        @Size(max = 150, message = "name must be at most 150 characters")
        String name,

        @NotBlank(message = "description must not be blank")
        @Size(max = 2000, message = "description must be at most 2000 characters")
        String description,

        @NotNull(message = "monthlyRent must not be null")
        @DecimalMin(value = "0.0", inclusive = false, message = "monthlyRent must be greater than zero")
        @Digits(integer = 10, fraction = 2, message = "monthlyRent must have at most 10 digits and 2 decimals")
        BigDecimal monthlyRent,

        LocalDate availableFrom,

        @JsonProperty("isFurnished")
        @NotNull(message = "isFurnished must not be null")
        Boolean isFurnished
) {}