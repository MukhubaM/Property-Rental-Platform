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

import propertyrental.platform.listing.api.dto.request.SetUnitFacilitiesRequest;
import propertyrental.platform.listing.api.dto.response.FacilityResponse;
import propertyrental.platform.listing.application.mapper.FacilityMapper;
import propertyrental.platform.listing.domain.FacilityNotFoundException;
import propertyrental.platform.listing.domain.UnitFacilityAlreadyExistsException;
import propertyrental.platform.listing.domain.UnitFacilityDuplicateIdsException;
import propertyrental.platform.listing.domain.UnitFacilityNotAttachedException;
import propertyrental.platform.listing.domain.UnitFacilityRentalUnitNotFoundException;
import propertyrental.platform.listing.infrastructure.persistence.entity.FacilityEntity;
import propertyrental.platform.listing.infrastructure.persistence.entity.UnitFacilityEntity;
import propertyrental.platform.listing.infrastructure.persistence.entity.UnitFacilityId;
import propertyrental.platform.listing.infrastructure.persistence.repository.FacilityRepository;
import propertyrental.platform.listing.infrastructure.persistence.repository.RentalUnitRepository;
import propertyrental.platform.listing.infrastructure.persistence.repository.UnitFacilityRepository;

@Service
@RequiredArgsConstructor
public class UnitFacilityService {

    private final UnitFacilityRepository unitFacilityRepository;
    private final RentalUnitRepository rentalUnitRepository;
    private final FacilityRepository facilityRepository;
    private final FacilityMapper facilityMapper;

    // This is for the facilities of a rental unit sorted by name (an empty list if there are none)
    @Transactional
    public List<FacilityResponse> getFacilities(UUID rentalUnitId) {
        requireRentalUnit(rentalUnitId);
        List<Long> facilityIds = unitFacilityRepository.findByIdRentalUnitId(rentalUnitId).stream()
                .map(link -> link.getId().getFacilityId())
                .toList();

        return toSortedResponses(facilityRepository.findAllById(facilityIds));
    }

    // This replaces the whole set (Everything happens in one transaction, either the new set is saved or nothing changes)
    @Transactional
    public List<FacilityResponse> replaceFacilities(UUID rentalUnitId, SetUnitFacilitiesRequest request) {
        requireRentalUnit(rentalUnitId);

        // This one reject the same id twice (400)
        List<Long> requested = request.facilityIds();
        Set<Long> wanted = new LinkedHashSet<>(requested);
        if (wanted.size() != requested.size()) {
            throw new UnitFacilityDuplicateIdsException();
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
        Set<Long> current = unitFacilityRepository.findByIdRentalUnitId(rentalUnitId).stream()
                .map(link -> link.getId().getFacilityId())
                .collect(Collectors.toSet());
        for (Long facilityId : current) {
            if (!wanted.contains(facilityId)) {
                unitFacilityRepository.deleteById(new UnitFacilityId(rentalUnitId, facilityId));
            }
        }
        for (Long facilityId : wanted) {
            if (!current.contains(facilityId)) {
                unitFacilityRepository.save(
                        new UnitFacilityEntity(new UnitFacilityId(rentalUnitId, facilityId)));
            }
        }

        return toSortedResponses(facilities);
    }

    @Transactional
    public FacilityResponse addFacility(UUID rentalUnitId, Long facilityId) {
        requireRentalUnit(rentalUnitId);
        FacilityEntity facility = facilityRepository.findById(facilityId)
                .orElseThrow(() -> new FacilityNotFoundException(facilityId));

        // This reject the request (409) if the rental unit already has this facility
        UnitFacilityId id = new UnitFacilityId(rentalUnitId, facilityId);
        if (unitFacilityRepository.existsById(id)) {
            throw new UnitFacilityAlreadyExistsException(facilityId);
        }

        unitFacilityRepository.save(new UnitFacilityEntity(id));

        return facilityMapper.toResponse(facility);
    }

    @Transactional
    public void removeFacility(UUID rentalUnitId, Long facilityId) {
        requireRentalUnit(rentalUnitId);
        if (!facilityRepository.existsById(facilityId)) {
            throw new FacilityNotFoundException(facilityId);
        }

        // 404 if the facility is not attached to this rental unit
        UnitFacilityId id = new UnitFacilityId(rentalUnitId, facilityId);
        if (!unitFacilityRepository.existsById(id)) {
            throw new UnitFacilityNotAttachedException(facilityId);
        }

        unitFacilityRepository.deleteById(id);
    }

    // Shared check (fails with the 404 exception when the rental unit does not exist)
    private void requireRentalUnit(UUID rentalUnitId) {
        if (!rentalUnitRepository.existsById(rentalUnitId)) {
            throw new UnitFacilityRentalUnitNotFoundException(rentalUnitId);
        }
    }

    private List<FacilityResponse> toSortedResponses(List<FacilityEntity> facilities) {

        return facilities.stream()
                .sorted(Comparator.comparing(FacilityEntity::getName, String.CASE_INSENSITIVE_ORDER))
                .map(facilityMapper::toResponse)
                .toList();
    }
}
