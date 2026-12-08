package propertyrental.platform.listing.infrastructure.persistence.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import propertyrental.platform.listing.infrastructure.persistence.entity.RentalUnitEntity;

@Repository
public interface RentalUnitRepository extends JpaRepository<RentalUnitEntity, UUID> {

    // A property's units is sorted by name, the service applies the optional filters
    List<RentalUnitEntity> findByPropertyIdOrderByNameAsc(UUID propertyId);

    // This is used by property delete (a property that still has rental units cannot be deleted)
    boolean existsByPropertyId(UUID propertyId);
}
