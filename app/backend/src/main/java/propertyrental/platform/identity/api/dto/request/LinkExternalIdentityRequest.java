package propertyrental.platform.identity.api.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record LinkExternalIdentityRequest(
        @NotBlank(message = "provider must not be blank")
        @Size(max = 50, message = "provider must be at most 50 characters")
        String provider,

        @NotBlank(message = "providerSubject must not be blank")
        @Size(max = 255, message = "providerSubject must be at most 255 characters")
        String providerSubject
) {}