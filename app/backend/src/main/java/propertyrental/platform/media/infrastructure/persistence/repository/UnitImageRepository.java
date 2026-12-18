package propertyrental.platform.media.infrastructure.persistence.repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import propertyrental.platform.media.infrastructure.persistence.entity.UnitImageEntity;

@Repository
public interface UnitImageRepository extends JpaRepository<UnitImageEntity, UUID> {

    // This is used by the list endpoint to check whether a unit's images is in display order
    List<UnitImageEntity> findByRentalUnitIdOrderByDisplayOrderAsc(UUID rentalUnitId);

    // This one is used by update and delete (the image only counts if it belongs to this rental unit)
    Optional<UnitImageEntity> findByIdAndRentalUnitId(UUID id, UUID rentalUnitId);

    // This is used by add to check if the display order is already used by the unit
    boolean existsByRentalUnitIdAndDisplayOrder(UUID rentalUnitId, Integer displayOrder);

    // This is used by update to check if the display order is used by a different image of the unit
    boolean existsByRentalUnitIdAndDisplayOrderAndIdNot(UUID rentalUnitId, Integer displayOrder, UUID id);
}