package propertyrental.platform.inquiry.infrastructure.persistence.repository;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import propertyrental.platform.inquiry.infrastructure.persistence.entity.FavouriteEntity;
import propertyrental.platform.inquiry.infrastructure.persistence.entity.FavouriteId;

@Repository
public interface FavouriteRepository extends JpaRepository<FavouriteEntity, FavouriteId> {

    // This is for user's favourites, newest first (the unit id breaks ties so the order is stable)
    List<FavouriteEntity> findByIdUserIdOrderByCreatedAtDescIdRentalUnitIdAsc(UUID userId);
}
