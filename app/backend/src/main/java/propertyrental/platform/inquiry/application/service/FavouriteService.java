package propertyrental.platform.inquiry.application.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import propertyrental.platform.identity.infrastructure.persistence.repository.UserRepository;
import propertyrental.platform.inquiry.api.dto.request.AddFavouriteRequest;
import propertyrental.platform.inquiry.api.dto.response.FavouriteResponse;
import propertyrental.platform.inquiry.application.mapper.FavouriteMapper;
import propertyrental.platform.inquiry.domain.FavouriteAlreadyExistsException;
import propertyrental.platform.inquiry.domain.FavouriteNotFoundException;
import propertyrental.platform.inquiry.domain.FavouriteRentalUnitNotFoundException;
import propertyrental.platform.inquiry.domain.FavouriteUserNotFoundException;
import propertyrental.platform.inquiry.infrastructure.persistence.entity.FavouriteId;
import propertyrental.platform.inquiry.infrastructure.persistence.repository.FavouriteRepository;
import propertyrental.platform.listing.infrastructure.persistence.repository.RentalUnitRepository;

@Service
@RequiredArgsConstructor
public class FavouriteService {

    private final FavouriteRepository favouriteRepository;
    private final UserRepository userRepository;
    private final RentalUnitRepository rentalUnitRepository;
    private final FavouriteMapper favouriteMapper;

    // This is for user's favourites, newest first (an empty list if there are none)
    @Transactional
    public List<FavouriteResponse> getFavourites(UUID userId) {
        requireUser(userId);

        return favouriteRepository.findByIdUserIdOrderByCreatedAtDescIdRentalUnitIdAsc(userId).stream()
                .map(favouriteMapper::toResponse)
                .toList();
    }

    @Transactional
    public FavouriteResponse addFavourite(UUID userId, AddFavouriteRequest request) {

        // 404 if the user or the rental unit doesn't exist
        requireUser(userId);
        UUID rentalUnitId = request.rentalUnitId();
        if (!rentalUnitRepository.existsById(rentalUnitId)) {
            throw new FavouriteRentalUnitNotFoundException(rentalUnitId);
        }

        // Reject the request (409) if the unit is already a favourite
        if (favouriteRepository.existsById(new FavouriteId(userId, rentalUnitId))) {
            throw new FavouriteAlreadyExistsException(rentalUnitId);
        }

        return favouriteMapper.toResponse(
                favouriteRepository.save(favouriteMapper.toEntity(userId, rentalUnitId, Instant.now())));
    }

    @Transactional
    public void removeFavourite(UUID userId, UUID rentalUnitId) {
        requireUser(userId);

        // 404 if the unit is not one of the user's favourites (Only the link is removed)
        FavouriteId id = new FavouriteId(userId, rentalUnitId);
        if (!favouriteRepository.existsById(id)) {
            throw new FavouriteNotFoundException(rentalUnitId);
        }

        favouriteRepository.deleteById(id);
    }

    // Shared check (fails with the 404 exception when the user does not exist)
    private void requireUser(UUID userId) {
        if (!userRepository.existsById(userId)) {
            throw new FavouriteUserNotFoundException(userId);
        }
    }
}
