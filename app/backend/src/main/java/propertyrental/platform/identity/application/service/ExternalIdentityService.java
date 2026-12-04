package propertyrental.platform.identity.application.service;

import java.util.Locale;
import java.util.UUID;
import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import propertyrental.platform.identity.api.dto.request.LinkExternalIdentityRequest;
import propertyrental.platform.identity.api.dto.response.ExternalIdentityResponse;
import propertyrental.platform.identity.application.mapper.ExternalIdentityMapper;
import propertyrental.platform.identity.domain.ExternalIdentityAlreadyLinkedException;
import propertyrental.platform.identity.domain.UserNotFoundException;
import propertyrental.platform.identity.infrastructure.persistence.entity.ExternalIdentityEntity;
import propertyrental.platform.identity.infrastructure.persistence.repository.ExternalIdentityRepository;
import propertyrental.platform.identity.infrastructure.persistence.repository.UserRepository;
import propertyrental.platform.identity.domain.ExternalIdentityNotFoundException;

@Service
@RequiredArgsConstructor
public class ExternalIdentityService {

    private final ExternalIdentityRepository externalIdentityRepository;
    private final UserRepository userRepository;
    private final ExternalIdentityMapper externalIdentityMapper;

    @Transactional
    public ExternalIdentityResponse linkIdentity(UUID userId, LinkExternalIdentityRequest request) {

        // 404 if the user doesn't exist
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }

        // Provider names are stored uppercase
        // The subject is an opaque id from the provider, only whitespace is trimmed
        String provider = request.provider().trim().toUpperCase(Locale.ROOT);
        String providerSubject = request.providerSubject().trim();

        // This reject the request (409) if this provider account is already linked to any user
        if (externalIdentityRepository.existsByProviderAndProviderSubject(provider, providerSubject)) {
            throw new ExternalIdentityAlreadyLinkedException(provider);
        }

        ExternalIdentityEntity saved = externalIdentityRepository.save(
                externalIdentityMapper.toEntity(userId, provider, providerSubject));

        return externalIdentityMapper.toResponse(saved);
    }

    // The identities linked to a user, oldest first (an empty list if there are none)
    @Transactional
    public List<ExternalIdentityResponse> getIdentities(UUID userId) {

        // 404 if the user doesn't exist
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }

        return externalIdentityRepository.findByUserIdOrderByCreatedAtAsc(userId).stream()
                .map(externalIdentityMapper::toResponse)
                .toList();
    }

    @Transactional
    public void removeIdentity(UUID userId, UUID identityId) {

        // 404 if the user doesn't exist
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }

        // Results in 404 if the identity doesn't exist or belongs to another user
        ExternalIdentityEntity identity = externalIdentityRepository.findByIdAndUserId(identityId, userId)
                .orElseThrow(() -> new ExternalIdentityNotFoundException(identityId));

        externalIdentityRepository.delete(identity);
    }
}