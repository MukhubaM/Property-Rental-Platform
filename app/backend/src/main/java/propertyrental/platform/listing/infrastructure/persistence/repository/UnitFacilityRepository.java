package propertyrental.platform.listing.infrastructure.persistence.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import propertyrental.platform.listing.infrastructure.persistence.entity.UnitFacilityEntity;
import propertyrental.platform.listing.infrastructure.persistence.entity.UnitFacilityId;

@Repository
public interface UnitFacilityRepository extends JpaRepository<UnitFacilityEntity, UnitFacilityId> {

    // All facility links of one rental unit (id.rentalUnitId is the unit part of the composite key)
    List<UnitFacilityEntity> findByIdRentalUnitId(UUID rentalUnitId);
}
