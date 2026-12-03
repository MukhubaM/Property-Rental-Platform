package propertyrental.platform.identity.infrastructure.persistence.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import propertyrental.platform.identity.infrastructure.persistence.entity.UserRoleEntity;
import propertyrental.platform.identity.infrastructure.persistence.entity.UserRoleId;

@Repository
public interface UserRoleRepository extends JpaRepository<UserRoleEntity, UserRoleId> {

    // All role links of one user (id.userId is the user part of the composite key)
    List<UserRoleEntity> findByIdUserId(UUID userId);
}