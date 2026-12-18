package propertyrental.platform.identity.api.dto.request;

import jakarta.validation.constraints.NotNull;

public record AssignRoleRequest(
        @NotNull(message = "roleId must not be null")
        Long roleId
) {}