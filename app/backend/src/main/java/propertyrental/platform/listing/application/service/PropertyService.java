package propertyrental.platform.listing.application.service;

import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import propertyrental.platform.identity.infrastructure.persistence.repository.UserRepository;
import propertyrental.platform.listing.api.dto.request.CreatePropertyRequest;
import propertyrental.platform.listing.api.dto.response.PropertyResponse;
import propertyrental.platform.listing.application.mapper.PropertyMapper;
import propertyrental.platform.listing.domain.PropertyLocationMismatchException;
import propertyrental.platform.listing.domain.PropertyReferenceNotFoundException;
import propertyrental.platform.listing.infrastructure.persistence.entity.ListingStatusEntity;
import propertyrental.platform.listing.infrastructure.persistence.entity.PropertyEntity;
import propertyrental.platform.listing.infrastructure.persistence.repository.ListingStatusRepository;
import propertyrental.platform.listing.infrastructure.persistence.repository.PropertyRepository;
import propertyrental.platform.listing.infrastructure.persistence.repository.PropertyTypeRepository;
import propertyrental.platform.location.infrastructure.persistence.entity.CityEntity;
import propertyrental.platform.location.infrastructure.persistence.entity.SuburbEntity;
import propertyrental.platform.location.infrastructure.persistence.repository.CityRepository;
import propertyrental.platform.location.infrastructure.persistence.repository.ProvinceRepository;
import propertyrental.platform.location.infrastructure.persistence.repository.SuburbRepository;
import propertyrental.platform.listing.domain.PropertyNotFoundException;

@Service
@RequiredArgsConstructor
public class PropertyService {

    private static final String DRAFT_STATUS_CODE = "DRAFT";

    private final PropertyRepository propertyRepository;
    private final UserRepository userRepository;
    private final PropertyTypeRepository propertyTypeRepository;
    private final ListingStatusRepository listingStatusRepository;
    private final ProvinceRepository provinceRepository;
    private final CityRepository cityRepository;
    private final SuburbRepository suburbRepository;
    private final PropertyMapper propertyMapper;

    @Transactional
    public PropertyResponse createProperty(CreatePropertyRequest request) {

        // Every reference must exist, otherwise 400 naming the field
        if (!userRepository.existsById(request.ownerId())) {
            throw new PropertyReferenceNotFoundException("ownerId", request.ownerId());
        }
        if (!propertyTypeRepository.existsById(request.propertyTypeId())) {
            throw new PropertyReferenceNotFoundException("propertyTypeId", request.propertyTypeId());
        }
        if (!provinceRepository.existsById(request.provinceId())) {
            throw new PropertyReferenceNotFoundException("provinceId", request.provinceId());
        }

        // The city must exist and belong to the province
        CityEntity city = cityRepository.findById(request.cityId())
                .orElseThrow(() -> new PropertyReferenceNotFoundException("cityId", request.cityId()));
        if (!city.getProvinceId().equals(request.provinceId())) {
            throw new PropertyLocationMismatchException(
                    "City " + request.cityId() + " does not belong to province " + request.provinceId());
        }

        // The suburb is optional, but when given it must exist and belong to the city
        if (request.suburbId() != null) {
            SuburbEntity suburb = suburbRepository.findById(request.suburbId())
                    .orElseThrow(() -> new PropertyReferenceNotFoundException("suburbId", request.suburbId()));
            if (!suburb.getCityId().equals(request.cityId())) {
                throw new PropertyLocationMismatchException(
                        "Suburb " + request.suburbId() + " does not belong to city " + request.cityId());
            }
        }

        // New properties always start as DRAFT
        Long draftStatusId = listingStatusRepository.findByCode(DRAFT_STATUS_CODE)
                .map(ListingStatusEntity::getId)
                .orElseThrow(() -> new IllegalStateException(
                        "Listing status " + DRAFT_STATUS_CODE + " is missing from the database"));

        PropertyEntity saved = propertyRepository.save(propertyMapper.toEntity(request, draftStatusId));

        return propertyMapper.toResponse(saved);
    }

    // This method returns the property or fail with 404 if the id doesn't exist
    @Transactional
    public PropertyResponse getPropertyById(UUID id) {

        return propertyRepository.findById(id)
                .map(propertyMapper::toResponse)
                .orElseThrow(() -> new PropertyNotFoundException(id));
    }
}
