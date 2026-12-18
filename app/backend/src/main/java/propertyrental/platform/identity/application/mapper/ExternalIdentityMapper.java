package propertyrental.platform.identity.application.mapper;

import java.util.UUID;

import org.springframework.stereotype.Component;

import propertyrental.platform.identity.api.dto.response.ExternalIdentityResponse;
import propertyrental.platform.identity.infrastructure.persistence.entity.ExternalIdentityEntity;

@Component
public class ExternalIdentityMapper {

    // This service passes in the user from the URL and the normalised provider and subject
    public ExternalIdentityEntity toEntity(UUID userId, String provider, String providerSubject) {
        ExternalIdentityEntity identity = new ExternalIdentityEntity();
        identity.setUserId(userId);
        identity.setProvider(provider);
        identity.setProviderSubject(providerSubject);

        return identity;
    }

    public ExternalIdentityResponse toResponse(ExternalIdentityEntity identity) {

        return new ExternalIdentityResponse(
                identity.getId(),
                identity.getUserId(),
                identity.getProvider(),
                identity.getProviderSubject(),
                identity.getCreatedAt());
    }
}