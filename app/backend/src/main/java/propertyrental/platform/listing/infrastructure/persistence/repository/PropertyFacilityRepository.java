package propertyrental.platform.listing.infrastructure.persistence.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import propertyrental.platform.listing.infrastructure.persistence.entity.PropertyFacilityEntity;
import propertyrental.platform.listing.infrastructure.persistence.entity.PropertyFacilityId;

@Repository
public interface PropertyFacilityRepository extends JpaRepository<PropertyFacilityEntity, PropertyFacilityId> {

    // All facility links of one property (id.propertyId is the property part of the composite key)
    List<PropertyFacilityEntity> findByIdPropertyId(UUID propertyId);
}