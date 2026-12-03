package propertyrental.platform.identity.infrastructure.persistence.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import propertyrental.platform.identity.infrastructure.persistence.entity.ExternalIdentityEntity;

@Repository
public interface ExternalIdentityRepository extends JpaRepository<ExternalIdentityEntity, UUID> {

    // This is used by link to check if the provider account already linked to any user
    boolean existsByProviderAndProviderSubject(String provider, String providerSubject);
}