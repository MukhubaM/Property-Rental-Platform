package propertyrental.platform.identity.infrastructure.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import propertyrental.platform.identity.infrastructure.persistence.entity.UserRoleEntity;
import propertyrental.platform.identity.infrastructure.persistence.entity.UserRoleId;

@Repository
public interface UserRoleRepository extends JpaRepository<UserRoleEntity, UserRoleId> {}