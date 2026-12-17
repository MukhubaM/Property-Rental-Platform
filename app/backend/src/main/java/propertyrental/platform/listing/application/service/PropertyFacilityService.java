package propertyrental.platform.listing.application.service;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import propertyrental.platform.listing.api.dto.request.SetPropertyFacilitiesRequest;
import propertyrental.platform.listing.api.dto.response.FacilityResponse;
import propertyrental.platform.listing.application.mapper.FacilityMapper;
import propertyrental.platform.listing.domain.FacilityNotFoundException;
import propertyrental.platform.listing.domain.PropertyFacilityAlreadyExistsException;
import propertyrental.platform.listing.domain.PropertyFacilityDuplicateIdsException;
import propertyrental.platform.listing.domain.PropertyFacilityNotAttachedException;
import propertyrental.platform.listing.domain.PropertyFacilityPropertyNotFoundException;
import propertyrental.platform.listing.infrastructure.persistence.entity.FacilityEntity;
import propertyrental.platform.listing.infrastructure.persistence.entity.PropertyFacilityEntity;
import propertyrental.platform.listing.infrastructure.persistence.entity.PropertyFacilityId;
import propertyrental.platform.listing.infrastructure.persistence.repository.FacilityRepository;
import propertyrental.platform.listing.infrastructure.persistence.repository.PropertyFacilityRepository;
import propertyrental.platform.listing.infrastructure.persistence.repository.PropertyRepository;

@Service
@RequiredArgsConstructor
public class PropertyFacilityService {

    private final PropertyFacilityRepository propertyFacilityRepository;
    private final PropertyRepository propertyRepository;
    private final FacilityRepository facilityRepository;
    private final FacilityMapper facilityMapper;

    // The facilities of a property, sorted by name (an empty list if there are none)
    @Transactional(readOnly = true)
    public List<FacilityResponse> getFacilities(UUID propertyId) {
        requireProperty(propertyId);
        List<Long> facilityIds = propertyFacilityRepository.findByIdPropertyId(propertyId).stream()
                .map(link -> link.getId().getFacilityId())
                .toList();
        return toSortedResponses(facilityRepository.findAllById(facilityIds));
    }

    // Replace the whole set. Everything happens in one transaction: either the new set is saved or nothing changes.
    @Transactional
    public List<FacilityResponse> replaceFacilities(UUID propertyId, SetPropertyFacilitiesRequest request) {
        requireProperty(propertyId);

        // Reject the same id twice (400)
        List<Long> requested = request.facilityIds();
        Set<Long> wanted = new LinkedHashSet<>(requested);
        if (wanted.size() != requested.size()) {
            throw new PropertyFacilityDuplicateIdsException();
        }

        // Every requested facility must exist (404 naming the first missing one)
        List<FacilityEntity> facilities = facilityRepository.findAllById(wanted);
        Set<Long> found = facilities.stream().map(FacilityEntity::getId).collect(Collectors.toSet());
        for (Long facilityId : wanted) {
            if (!found.contains(facilityId)) {
                throw new FacilityNotFoundException(facilityId);
            }
        }

        // This removes the links that are no longer wanted and add the new ones
        Set<Long> current = propertyFacilityRepository.findByIdPropertyId(propertyId).stream()
                .map(link -> link.getId().getFacilityId())
                .collect(Collectors.toSet());
        for (Long facilityId : current) {
            if (!wanted.contains(facilityId)) {
                propertyFacilityRepository.deleteById(new PropertyFacilityId(propertyId, facilityId));
            }
        }
        for (Long facilityId : wanted) {
            if (!current.contains(facilityId)) {
                propertyFacilityRepository.save(
                        new PropertyFacilityEntity(new PropertyFacilityId(propertyId, facilityId)));
            }
        }

        return toSortedResponses(facilities);
    }

    @Transactional
    public FacilityResponse addFacility(UUID propertyId, Long facilityId) {
        requireProperty(propertyId);
        FacilityEntity facility = facilityRepository.findById(facilityId)
                .orElseThrow(() -> new FacilityNotFoundException(facilityId));

        // This rejects the request (409) if the property already has this facility
        PropertyFacilityId id = new PropertyFacilityId(propertyId, facilityId);
        if (propertyFacilityRepository.existsById(id)) {
            throw new PropertyFacilityAlreadyExistsException(facilityId);
        }

        propertyFacilityRepository.save(new PropertyFacilityEntity(id));

        return facilityMapper.toResponse(facility);
    }

    @Transactional
    public void removeFacility(UUID propertyId, Long facilityId) {
        requireProperty(propertyId);
        if (!facilityRepository.existsById(facilityId)) {
            throw new FacilityNotFoundException(facilityId);
        }

        // 404 if the facility is not attached to this property
        PropertyFacilityId id = new PropertyFacilityId(propertyId, facilityId);
        if (!propertyFacilityRepository.existsById(id)) {
            throw new PropertyFacilityNotAttachedException(facilityId);
        }

        propertyFacilityRepository.deleteById(id);
    }

    // Shared check (fails with the 404 exception when the property does not exist)
    private void requireProperty(UUID propertyId) {
        if (!propertyRepository.existsById(propertyId)) {
            throw new PropertyFacilityPropertyNotFoundException(propertyId);
        }
    }

    private List<FacilityResponse> toSortedResponses(List<FacilityEntity> facilities) {

        return facilities.stream()
                .sorted(Comparator.comparing(FacilityEntity::getName, String.CASE_INSENSITIVE_ORDER))
                .map(facilityMapper::toResponse)
                .toList();
    }
}