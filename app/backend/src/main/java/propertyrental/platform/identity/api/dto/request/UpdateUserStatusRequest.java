package propertyrental.platform.identity.api.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.NotNull;

public record UpdateUserStatusRequest(
        @JsonProperty("isActive")
        @NotNull(message = "isActive must not be null")
        Boolean isActive
) {}