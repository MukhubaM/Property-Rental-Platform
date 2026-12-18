package propertyrental.platform.identity.infrastructure.persistence.repository;

import java.util.UUID;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import propertyrental.platform.identity.infrastructure.persistence.entity.ExternalIdentityEntity;

@Repository
public interface ExternalIdentityRepository extends JpaRepository<ExternalIdentityEntity, UUID> {

    // This is used by link to check if the provider account already linked to any user
    boolean existsByProviderAndProviderSubject(String provider, String providerSubject);

    // A user's identities, oldest link first
    List<ExternalIdentityEntity> findByUserIdOrderByCreatedAtAsc(UUID userId);

    // The identity only counts if it belongs to this user
    Optional<ExternalIdentityEntity> findByIdAndUserId(UUID id, UUID userId);
}