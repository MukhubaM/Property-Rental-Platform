package propertyrental.platform.identity.infrastructure.persistence.repository;

import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import propertyrental.platform.identity.infrastructure.persistence.entity.UserEntity;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, UUID> {

    // Used by create: is this email already registered (any letter case)?
    boolean existsByEmailIgnoreCase(String email);

    // Used by update: is this email used by a different user?
    boolean existsByEmailIgnoreCaseAndIdNot(String email, UUID id);

    // Used by the list endpoint when the isActive filter is given
    Page<UserEntity> findByActive(boolean active, Pageable pageable);
}
