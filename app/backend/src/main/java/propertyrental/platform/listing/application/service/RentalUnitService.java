package propertyrental.platform.listing.application.service;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import propertyrental.platform.listing.api.dto.request.CreateRentalUnitRequest;
import propertyrental.platform.listing.api.dto.request.UpdateRentalUnitRequest;
import propertyrental.platform.listing.api.dto.response.RentalUnitResponse;
import propertyrental.platform.listing.application.mapper.RentalUnitMapper;
import propertyrental.platform.listing.domain.RentalUnitInUseException;
import propertyrental.platform.listing.domain.RentalUnitNotFoundException;
import propertyrental.platform.listing.domain.RentalUnitPropertyNotFoundException;
import propertyrental.platform.listing.domain.RentalUnitReferenceNotFoundException;
import propertyrental.platform.listing.infrastructure.persistence.entity.AvailabilityStatusEntity;
import propertyrental.platform.listing.infrastructure.persistence.entity.RentalUnitEntity;
import propertyrental.platform.listing.infrastructure.persistence.repository.AvailabilityStatusRepository;
import propertyrental.platform.listing.infrastructure.persistence.repository.PropertyRepository;
import propertyrental.platform.listing.infrastructure.persistence.repository.RentalUnitRepository;
import propertyrental.platform.listing.infrastructure.persistence.repository.UnitTypeRepository;

@Service
@RequiredArgsConstructor
public class RentalUnitService {

    private static final String AVAILABLE_STATUS_CODE = "AVAILABLE";

    private final RentalUnitRepository rentalUnitRepository;
    private final PropertyRepository propertyRepository;
    private final UnitTypeRepository unitTypeRepository;
    private final AvailabilityStatusRepository availabilityStatusRepository;
    private final RentalUnitMapper rentalUnitMapper;

    @Transactional
    public RentalUnitResponse createRentalUnit(UUID propertyId, CreateRentalUnitRequest request) {

        // 404 if the property doesn't exist, then 400 naming any unknown lookup
        requireProperty(propertyId);
        requireUnitType(request.unitTypeId());
        Long availabilityStatusId = resolveAvailabilityStatus(request.availabilityStatusId());

        RentalUnitEntity saved = rentalUnitRepository.save(
                rentalUnitMapper.toEntity(propertyId, request, availabilityStatusId));

        return rentalUnitMapper.toResponse(saved);
    }

    @Transactional
    public RentalUnitResponse getRentalUnitById(UUID id) {

        return rentalUnitMapper.toResponse(findOrThrow(id));
    }

    // A property's units sorted by name, with optional filters combined with AND
    @Transactional
    public List<RentalUnitResponse> getRentalUnits(UUID propertyId, Long availabilityStatusId, Boolean isFurnished) {
        requireProperty(propertyId);

        return rentalUnitRepository.findByPropertyIdOrderByNameAsc(propertyId).stream()
                .filter(unit -> availabilityStatusId == null
                        || unit.getAvailabilityStatusId().equals(availabilityStatusId))
                .filter(unit -> isFurnished == null || unit.isFurnished() == isFurnished)
                .map(rentalUnitMapper::toResponse)
                .toList();
    }

    @Transactional
    public RentalUnitResponse updateRentalUnit(UUID id, UpdateRentalUnitRequest request) {
        RentalUnitEntity unit = findOrThrow(id);

        requireUnitType(request.unitTypeId());
        requireAvailabilityStatus(request.availabilityStatusId());

        rentalUnitMapper.updateEntity(unit, request);

        return rentalUnitMapper.toResponse(rentalUnitRepository.save(unit));
    }

    @Transactional
    public void deleteRentalUnit(UUID id) {
        RentalUnitEntity unit = findOrThrow(id);

        try {
            rentalUnitRepository.delete(unit);
            rentalUnitRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new RentalUnitInUseException(id);
        }
    }

    private RentalUnitEntity findOrThrow(UUID id) {

        return rentalUnitRepository.findById(id)
                .orElseThrow(() -> new RentalUnitNotFoundException(id));
    }

    private void requireProperty(UUID propertyId) {
        if (!propertyRepository.existsById(propertyId)) {
            throw new RentalUnitPropertyNotFoundException(propertyId);
        }
    }

    private void requireUnitType(Long unitTypeId) {
        if (!unitTypeRepository.existsById(unitTypeId)) {
            throw new RentalUnitReferenceNotFoundException("unitTypeId", unitTypeId);
        }
    }

    private void requireAvailabilityStatus(Long availabilityStatusId) {
        if (!availabilityStatusRepository.existsById(availabilityStatusId)) {
            throw new RentalUnitReferenceNotFoundException("availabilityStatusId", availabilityStatusId);
        }
    }

    // A given status must exist. When none is given, the AVAILABLE status is used.
    private Long resolveAvailabilityStatus(Long requestedId) {
        if (requestedId != null) {
            requireAvailabilityStatus(requestedId);

            return requestedId;
        }

        return availabilityStatusRepository.findByCode(AVAILABLE_STATUS_CODE)
                .map(AvailabilityStatusEntity::getId)
                .orElseThrow(() -> new IllegalStateException(
                        "Availability status " + AVAILABLE_STATUS_CODE + " is missing from the database"));
    }
}