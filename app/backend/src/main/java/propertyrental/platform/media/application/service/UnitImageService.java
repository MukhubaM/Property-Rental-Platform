package propertyrental.platform.media.application.service;

import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import propertyrental.platform.listing.infrastructure.persistence.repository.RentalUnitRepository;
import propertyrental.platform.media.api.dto.request.CreateUnitImageRequest;
import propertyrental.platform.media.api.dto.request.UpdateUnitImageRequest;
import propertyrental.platform.media.api.dto.response.UnitImageResponse;
import propertyrental.platform.media.application.mapper.UnitImageMapper;
import propertyrental.platform.media.domain.UnitImageNotFoundException;
import propertyrental.platform.media.domain.UnitImageOrderTakenException;
import propertyrental.platform.media.domain.UnitImageRentalUnitNotFoundException;
import propertyrental.platform.media.infrastructure.persistence.entity.UnitImageEntity;
import propertyrental.platform.media.infrastructure.persistence.repository.UnitImageRepository;

@Service
@RequiredArgsConstructor
public class UnitImageService {

    private final UnitImageRepository unitImageRepository;
    private final RentalUnitRepository rentalUnitRepository;
    private final UnitImageMapper unitImageMapper;

    // A unit's images in display order (an empty list if there are none)
    @Transactional(readOnly = true)
    public List<UnitImageResponse> getImages(UUID rentalUnitId) {
        requireRentalUnit(rentalUnitId);
        return unitImageRepository.findByRentalUnitIdOrderByDisplayOrderAsc(rentalUnitId).stream()
                .map(unitImageMapper::toResponse)
                .toList();
    }

    @Transactional
    public UnitImageResponse addImage(UUID rentalUnitId, CreateUnitImageRequest request) {
        // Fail with 404 if the rental unit doesn't exist
        requireRentalUnit(rentalUnitId);

        // Reject the request (409) if another image of the unit already uses this display order
        if (unitImageRepository.existsByRentalUnitIdAndDisplayOrder(rentalUnitId, request.displayOrder())) {
            throw new UnitImageOrderTakenException(request.displayOrder());
        }

        UnitImageEntity saved = unitImageRepository.save(unitImageMapper.toEntity(rentalUnitId, request));
        return unitImageMapper.toResponse(saved);
    }

    @Transactional
    public UnitImageResponse updateImage(UUID rentalUnitId, UUID imageId, UpdateUnitImageRequest request) {
        requireRentalUnit(rentalUnitId);

        // The image must exist and belong to this rental unit, otherwise 404
        UnitImageEntity image = findImageOrThrow(rentalUnitId, imageId);

        // Reject the update (409) if a different image of the unit already uses this display order
        if (unitImageRepository.existsByRentalUnitIdAndDisplayOrderAndIdNot(
                rentalUnitId, request.displayOrder(), imageId)) {
            throw new UnitImageOrderTakenException(request.displayOrder());
        }

        unitImageMapper.updateEntity(image, request);
        return unitImageMapper.toResponse(unitImageRepository.save(image));
    }

    @Transactional
    public void deleteImage(UUID rentalUnitId, UUID imageId) {
        requireRentalUnit(rentalUnitId);
        unitImageRepository.delete(findImageOrThrow(rentalUnitId, imageId));
    }

    // Shared check: fails with the 404 exception when the rental unit does not exist
    private void requireRentalUnit(UUID rentalUnitId) {
        if (!rentalUnitRepository.existsById(rentalUnitId)) {
            throw new UnitImageRentalUnitNotFoundException(rentalUnitId);
        }
    }

    // Shared lookup: the image must belong to the rental unit in the URL
    private UnitImageEntity findImageOrThrow(UUID rentalUnitId, UUID imageId) {
        return unitImageRepository.findByIdAndRentalUnitId(imageId, rentalUnitId)
                .orElseThrow(() -> new UnitImageNotFoundException(imageId));
    }
}
