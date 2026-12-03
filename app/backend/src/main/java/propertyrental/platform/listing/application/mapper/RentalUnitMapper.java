package propertyrental.platform.listing.application.mapper;

import java.util.UUID;

import org.springframework.stereotype.Component;

import propertyrental.platform.listing.api.dto.request.CreateRentalUnitRequest;
import propertyrental.platform.listing.api.dto.request.UpdateRentalUnitRequest;
import propertyrental.platform.listing.api.dto.response.RentalUnitResponse;
import propertyrental.platform.listing.infrastructure.persistence.entity.RentalUnitEntity;

@Component
public class RentalUnitMapper {

    // The service passes in the property from the URL and the resolved availability status
    public RentalUnitEntity toEntity(UUID propertyId, CreateRentalUnitRequest request, Long availabilityStatusId) {
        RentalUnitEntity unit = new RentalUnitEntity();
        unit.setPropertyId(propertyId);
        unit.setUnitTypeId(request.unitTypeId());
        unit.setAvailabilityStatusId(availabilityStatusId);
        unit.setName(request.name());
        unit.setDescription(request.description());
        unit.setMonthlyRent(request.monthlyRent());
        unit.setAvailableFrom(request.availableFrom());
        unit.setFurnished(Boolean.TRUE.equals(request.isFurnished()));

        return unit;
    }

    // This applies an update request in place, the property is deliberately not touched
    public void updateEntity(RentalUnitEntity unit, UpdateRentalUnitRequest request) {
        unit.setUnitTypeId(request.unitTypeId());
        unit.setAvailabilityStatusId(request.availabilityStatusId());
        unit.setName(request.name());
        unit.setDescription(request.description());
        unit.setMonthlyRent(request.monthlyRent());
        unit.setAvailableFrom(request.availableFrom());
        unit.setFurnished(request.isFurnished());
    }

    public RentalUnitResponse toResponse(RentalUnitEntity unit) {

        return new RentalUnitResponse(
                unit.getId(),
                unit.getPropertyId(),
                unit.getUnitTypeId(),
                unit.getAvailabilityStatusId(),
                unit.getName(),
                unit.getDescription(),
                unit.getMonthlyRent(),
                unit.getAvailableFrom(),
                unit.isFurnished(),
                unit.getCreatedAt(),
                unit.getUpdatedAt());
    }
}