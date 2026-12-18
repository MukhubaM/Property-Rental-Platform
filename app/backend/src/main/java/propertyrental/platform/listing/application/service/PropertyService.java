package propertyrental.platform.listing.application.service;

import java.util.UUID;
import java.util.ArrayList;
import java.util.List;

import lombok.RequiredArgsConstructor;

import jakarta.persistence.criteria.Predicate;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.dao.DataIntegrityViolationException;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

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
import propertyrental.platform.listing.domain.InvalidPropertyPageRequestException;
import propertyrental.platform.shared.PageResponse;
import propertyrental.platform.listing.api.dto.request.UpdatePropertyRequest;
import propertyrental.platform.listing.domain.PropertyInUseException;
import propertyrental.platform.listing.infrastructure.persistence.repository.RentalUnitRepository;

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
    private final RentalUnitRepository rentalUnitRepository;
    private final PropertyMapper propertyMapper;

    private static final String PUBLISHED_STATUS_CODE = "PUBLISHED";
    private static final int MAX_PAGE_SIZE = 100;


    @Transactional
    public PropertyResponse createProperty(CreatePropertyRequest request) {

        // The owner must exist, otherwise 400 naming the field
        if (!userRepository.existsById(request.ownerId())) {
            throw new PropertyReferenceNotFoundException("ownerId", request.ownerId());
        }
        requireTypeAndLocation(request.propertyTypeId(), request.provinceId(), request.cityId(), request.suburbId());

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

    // A page of properties, newest first. Every filter is optional and filters combine with AND No listing status given, only PUBLISHED properties are returned
    @Transactional
    public PageResponse<PropertyResponse> getProperties(int page, int size, Long provinceId, Long cityId,
                                                        Long suburbId, Long propertyTypeId,
                                                        Long listingStatusId, UUID ownerId) {
        if (page < 0) {
            throw new InvalidPropertyPageRequestException("page must be zero or more");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidPropertyPageRequestException("size must be between 1 and " + MAX_PAGE_SIZE);
        }

        Long statusFilter = (listingStatusId != null) ? listingStatusId : publishedStatusId();

        // Newest first, with the id as a tie-breaker so paging is stable
        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id")));

        Page<PropertyEntity> result = propertyRepository.findAll(
                hasFilters(provinceId, cityId, suburbId, propertyTypeId, statusFilter, ownerId), pageable);

        return PageResponse.from(result.map(propertyMapper::toResponse));
    }

    // Only the filters that were given become predicates
    private Specification<PropertyEntity> hasFilters(Long provinceId, Long cityId, Long suburbId,
                                                     Long propertyTypeId, Long listingStatusId, UUID ownerId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (provinceId != null) {
                predicates.add(cb.equal(root.get("provinceId"), provinceId));
            }
            if (cityId != null) {
                predicates.add(cb.equal(root.get("cityId"), cityId));
            }
            if (suburbId != null) {
                predicates.add(cb.equal(root.get("suburbId"), suburbId));
            }
            if (propertyTypeId != null) {
                predicates.add(cb.equal(root.get("propertyTypeId"), propertyTypeId));
            }
            if (listingStatusId != null) {
                predicates.add(cb.equal(root.get("listingStatusId"), listingStatusId));
            }
            if (ownerId != null) {
                predicates.add(cb.equal(root.get("ownerId"), ownerId));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private Long publishedStatusId() {

        return listingStatusRepository.findByCode(PUBLISHED_STATUS_CODE)
                .map(ListingStatusEntity::getId)
                .orElseThrow(() -> new IllegalStateException(
                        "Listing status " + PUBLISHED_STATUS_CODE + " is missing from the database"));
    }

    @Transactional
    public PropertyResponse updateProperty(UUID id, UpdatePropertyRequest request) {

        // 404 if the property doesn't exist
        PropertyEntity property = propertyRepository.findById(id)
                .orElseThrow(() -> new PropertyNotFoundException(id));

        // Every reference must exist and the location must be consistent, otherwise 400 naming the field
        requireTypeAndLocation(request.propertyTypeId(), request.provinceId(), request.cityId(), request.suburbId());
        if (!listingStatusRepository.existsById(request.listingStatusId())) {
            throw new PropertyReferenceNotFoundException("listingStatusId", request.listingStatusId());
        }

        propertyMapper.updateEntity(property, request);

        return propertyMapper.toResponse(propertyRepository.save(property));
    }

    // Shared by create and update (the type, province, city and suburb must exist and the city must belong to the province and the suburb to the city)
    private void requireTypeAndLocation(Long propertyTypeId, Long provinceId, Long cityId, Long suburbId) {
        if (!propertyTypeRepository.existsById(propertyTypeId)) {
            throw new PropertyReferenceNotFoundException("propertyTypeId", propertyTypeId);
        }
        if (!provinceRepository.existsById(provinceId)) {
            throw new PropertyReferenceNotFoundException("provinceId", provinceId);
        }

        CityEntity city = cityRepository.findById(cityId)
                .orElseThrow(() -> new PropertyReferenceNotFoundException("cityId", cityId));
        if (!city.getProvinceId().equals(provinceId)) {
            throw new PropertyLocationMismatchException(
                    "City " + cityId + " does not belong to province " + provinceId);
        }

        // The suburb is optional but when given it must exist and belong to the city
        if (suburbId != null) {
            SuburbEntity suburb = suburbRepository.findById(suburbId)
                    .orElseThrow(() -> new PropertyReferenceNotFoundException("suburbId", suburbId));
            if (!suburb.getCityId().equals(cityId)) {
                throw new PropertyLocationMismatchException(
                        "Suburb " + suburbId + " does not belong to city " + cityId);
            }
        }
    }

    @Transactional
    public void deleteProperty(UUID id) {

        // 404 if the property doesn't exist
        PropertyEntity property = propertyRepository.findById(id)
                .orElseThrow(() -> new PropertyNotFoundException(id));

        // A property with rental units is never deleted, whatever the foreign key rule says
        if (rentalUnitRepository.existsByPropertyId(id)) {
            throw new PropertyInUseException(id);
        }

        try {
            propertyRepository.delete(property);
            propertyRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new PropertyInUseException(id);
        }
    }
}
