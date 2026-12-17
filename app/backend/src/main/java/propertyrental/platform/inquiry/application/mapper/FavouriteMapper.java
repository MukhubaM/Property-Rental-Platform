package propertyrental.platform.inquiry.application.mapper;

import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Component;

import propertyrental.platform.inquiry.api.dto.response.FavouriteResponse;
import propertyrental.platform.inquiry.infrastructure.persistence.entity.FavouriteEntity;
import propertyrental.platform.inquiry.infrastructure.persistence.entity.FavouriteId;

@Component
public class FavouriteMapper {

    public FavouriteEntity toEntity(UUID userId, UUID rentalUnitId, Instant createdAt) {

        return new FavouriteEntity(new FavouriteId(userId, rentalUnitId), createdAt);
    }

    public FavouriteResponse toResponse(FavouriteEntity favourite) {

        return new FavouriteResponse(
                favourite.getId().getUserId(),
                favourite.getId().getRentalUnitId(),
                favourite.getCreatedAt());
    }
}
