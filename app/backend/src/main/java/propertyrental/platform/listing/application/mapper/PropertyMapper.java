package propertyrental.platform.listing.application.mapper;

import org.springframework.stereotype.Component;

import propertyrental.platform.listing.api.dto.request.CreatePropertyRequest;
import propertyrental.platform.listing.api.dto.response.PropertyResponse;
import propertyrental.platform.listing.infrastructure.persistence.entity.PropertyEntity;
import propertyrental.platform.listing.api.dto.request.UpdatePropertyRequest;
@Component
public class PropertyMapper {

    // This builds a new entity from a create request. The listing status is chosen by the service, not the client.
    public PropertyEntity toEntity(CreatePropertyRequest request, Long listingStatusId) {
        PropertyEntity property = new PropertyEntity();
        property.setOwnerId(request.ownerId());
        property.setPropertyTypeId(request.propertyTypeId());
        property.setListingStatusId(listingStatusId);
        property.setProvinceId(request.provinceId());
        property.setCityId(request.cityId());
        property.setSuburbId(request.suburbId());
        property.setTitle(request.title());
        property.setDescription(request.description());
        property.setStreetAddress(request.streetAddress());
        property.setPostalCode(request.postalCode());
        property.setLatitude(request.latitude());
        property.setLongitude(request.longitude());

        return property;
    }

    // This method applies an update request in place; The owner is deliberately not touched
    public void updateEntity(PropertyEntity property, UpdatePropertyRequest request) {
        property.setPropertyTypeId(request.propertyTypeId());
        property.setListingStatusId(request.listingStatusId());
        property.setProvinceId(request.provinceId());
        property.setCityId(request.cityId());
        property.setSuburbId(request.suburbId());
        property.setTitle(request.title());
        property.setDescription(request.description());
        property.setStreetAddress(request.streetAddress());
        property.setPostalCode(request.postalCode());
        property.setLatitude(request.latitude());
        property.setLongitude(request.longitude());
    }

    // This convert an entity to the response DTO so that the entity is never exposed
    public PropertyResponse toResponse(PropertyEntity property) {

        return new PropertyResponse(
                property.getId(),
                property.getOwnerId(),
                property.getPropertyTypeId(),
                property.getListingStatusId(),
                property.getProvinceId(),
                property.getCityId(),
                property.getSuburbId(),
                property.getTitle(),
                property.getDescription(),
                property.getStreetAddress(),
                property.getPostalCode(),
                property.getLatitude(),
                property.getLongitude(),
                property.getCreatedAt(),
                property.getUpdatedAt()
        );
    }
}
