package propertyrental.platform.inquiry.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import propertyrental.platform.identity.infrastructure.persistence.repository.UserRepository;
import propertyrental.platform.inquiry.api.dto.request.AddFavouriteRequest;
import propertyrental.platform.inquiry.api.dto.response.FavouriteResponse;
import propertyrental.platform.inquiry.application.mapper.FavouriteMapper;
import propertyrental.platform.inquiry.application.service.FavouriteService;
import propertyrental.platform.inquiry.domain.FavouriteAlreadyExistsException;
import propertyrental.platform.inquiry.domain.FavouriteNotFoundException;
import propertyrental.platform.inquiry.domain.FavouriteRentalUnitNotFoundException;
import propertyrental.platform.inquiry.domain.FavouriteUserNotFoundException;
import propertyrental.platform.inquiry.infrastructure.persistence.entity.FavouriteEntity;
import propertyrental.platform.inquiry.infrastructure.persistence.entity.FavouriteId;
import propertyrental.platform.inquiry.infrastructure.persistence.repository.FavouriteRepository;
import propertyrental.platform.listing.infrastructure.persistence.repository.RentalUnitRepository;

class FavouriteServiceTest {

    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID UNIT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID OTHER_UNIT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final Instant NEWER = Instant.parse("2026-11-27T09:00:00Z");
    private static final Instant OLDER = Instant.parse("2026-11-27T08:00:00Z");

    private final FavouriteRepository favouriteRepository = mock(FavouriteRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final RentalUnitRepository rentalUnitRepository = mock(RentalUnitRepository.class);
    private final FavouriteService service = new FavouriteService(
            favouriteRepository, userRepository, rentalUnitRepository, new FavouriteMapper());

    private FavouriteEntity favourite(UUID unitId, Instant createdAt) {

        return new FavouriteEntity(new FavouriteId(USER_ID, unitId), createdAt);
    }

    // ---- list ----
    @Test
    void getFavouritesReturnsTheFavouritesInTheRepositoryOrder() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(favouriteRepository.findByIdUserIdOrderByCreatedAtDescIdRentalUnitIdAsc(USER_ID))
                .thenReturn(List.of(favourite(OTHER_UNIT_ID, NEWER), favourite(UNIT_ID, OLDER)));

        assertThat(service.getFavourites(USER_ID)).containsExactly(
                new FavouriteResponse(USER_ID, OTHER_UNIT_ID, NEWER),
                new FavouriteResponse(USER_ID, UNIT_ID, OLDER));
    }

    @Test
    void getFavouritesReturnsAnEmptyListWhenThereAreNone() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(favouriteRepository.findByIdUserIdOrderByCreatedAtDescIdRentalUnitIdAsc(USER_ID))
                .thenReturn(List.of());

        assertThat(service.getFavourites(USER_ID)).isEmpty();
    }

    @Test
    void getFavouritesThrowsWhenTheUserDoesNotExist() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.getFavourites(USER_ID))
                .isInstanceOf(FavouriteUserNotFoundException.class)
                .hasMessageContaining(USER_ID.toString());
    }

    // ---- add ----
    @Test
    void addSavesTheFavouriteWithATimestamp() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);
        when(favouriteRepository.existsById(new FavouriteId(USER_ID, UNIT_ID))).thenReturn(false);
        when(favouriteRepository.save(any(FavouriteEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        FavouriteResponse response = service.addFavourite(USER_ID, new AddFavouriteRequest(UNIT_ID));

        assertThat(response.userId()).isEqualTo(USER_ID);
        assertThat(response.rentalUnitId()).isEqualTo(UNIT_ID);
        assertThat(response.createdAt()).isNotNull();
        ArgumentCaptor<FavouriteEntity> saved = ArgumentCaptor.forClass(FavouriteEntity.class);
        verify(favouriteRepository).save(saved.capture());
        assertThat(saved.getValue().getId()).isEqualTo(new FavouriteId(USER_ID, UNIT_ID));
        assertThat(saved.getValue().getCreatedAt()).isNotNull();
    }

    @Test
    void addThrowsWhenTheUserDoesNotExist() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.addFavourite(USER_ID, new AddFavouriteRequest(UNIT_ID)))
                .isInstanceOf(FavouriteUserNotFoundException.class);
        verify(favouriteRepository, never()).save(any());
    }

    @Test
    void addThrowsWhenTheRentalUnitDoesNotExist() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.addFavourite(USER_ID, new AddFavouriteRequest(UNIT_ID)))
                .isInstanceOf(FavouriteRentalUnitNotFoundException.class)
                .hasMessageContaining(UNIT_ID.toString());
        verify(favouriteRepository, never()).save(any());
    }

    @Test
    void addThrowsWhenTheUnitIsAlreadyAFavourite() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);
        when(favouriteRepository.existsById(new FavouriteId(USER_ID, UNIT_ID))).thenReturn(true);

        assertThatThrownBy(() -> service.addFavourite(USER_ID, new AddFavouriteRequest(UNIT_ID)))
                .isInstanceOf(FavouriteAlreadyExistsException.class);
        verify(favouriteRepository, never()).save(any());
    }

    // ---- remove ----
    @Test
    void removeDeletesTheFavourite() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(favouriteRepository.existsById(new FavouriteId(USER_ID, UNIT_ID))).thenReturn(true);

        service.removeFavourite(USER_ID, UNIT_ID);

        verify(favouriteRepository).deleteById(new FavouriteId(USER_ID, UNIT_ID));
    }

    @Test
    void removeThrowsWhenTheUserDoesNotExist() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.removeFavourite(USER_ID, UNIT_ID))
                .isInstanceOf(FavouriteUserNotFoundException.class);
        verify(favouriteRepository, never()).deleteById(any());
    }

    @Test
    void removeThrowsWhenTheUnitIsNotAFavourite() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(favouriteRepository.existsById(new FavouriteId(USER_ID, UNIT_ID))).thenReturn(false);

        assertThatThrownBy(() -> service.removeFavourite(USER_ID, UNIT_ID))
                .isInstanceOf(FavouriteNotFoundException.class)
                .hasMessageContaining(UNIT_ID.toString());
        verify(favouriteRepository, never()).deleteById(any());
    }
}
