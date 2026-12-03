package propertyrental.platform.media.application.mapper;

import java.util.UUID;

import org.springframework.stereotype.Component;

import propertyrental.platform.media.api.dto.request.CreateUnitImageRequest;
import propertyrental.platform.media.api.dto.request.UpdateUnitImageRequest;
import propertyrental.platform.media.api.dto.response.UnitImageResponse;
import propertyrental.platform.media.infrastructure.persistence.entity.UnitImageEntity;

@Component
public class UnitImageMapper {

    // This build a new entity for a rental unit from a create request (the id is generated)
    public UnitImageEntity toEntity(UUID rentalUnitId, CreateUnitImageRequest request) {
        UnitImageEntity image = new UnitImageEntity();
        image.setRentalUnitId(rentalUnitId);
        image.setImageUrl(request.imageUrl());
        image.setAltText(request.altText());
        image.setDisplayOrder(request.displayOrder());

        return image;
    }

    // This applies an update request to an existing entity in place
    public void updateEntity(UnitImageEntity image, UpdateUnitImageRequest request) {
        image.setImageUrl(request.imageUrl());
        image.setAltText(request.altText());
        image.setDisplayOrder(request.displayOrder());
    }

    // This method convert an entity to the response DTO so that the entity is never exposed
    public UnitImageResponse toResponse(UnitImageEntity image) {

        return new UnitImageResponse(
                image.getId(),
                image.getRentalUnitId(),
                image.getImageUrl(),
                image.getAltText(),
                image.getDisplayOrder()
        );
    }
}
