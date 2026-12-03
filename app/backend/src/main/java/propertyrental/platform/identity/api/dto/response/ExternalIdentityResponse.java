package propertyrental.platform.identity.api.dto.response;

import java.time.Instant;
import java.util.UUID;

public record ExternalIdentityResponse(
        UUID id,
        UUID userId,
        String provider,
        String providerSubject,
        Instant createdAt
) {}