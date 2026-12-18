package propertyrental.platform.identity.api.dto.response;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.Instant;
import java.util.UUID;

// There is deliberately no password or hash field here
public record UserResponse(
        UUID id,
        String fullName,
        String email,
        String phoneNumber,
        @JsonProperty("isActive") boolean isActive,
        Instant createdAt
) {}