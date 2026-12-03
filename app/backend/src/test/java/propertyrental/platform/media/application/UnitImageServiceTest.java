package propertyrental.platform.media.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import propertyrental.platform.listing.infrastructure.persistence.repository.RentalUnitRepository;
import propertyrental.platform.media.api.dto.request.CreateUnitImageRequest;
import propertyrental.platform.media.api.dto.request.UpdateUnitImageRequest;
import propertyrental.platform.media.api.dto.response.UnitImageResponse;
import propertyrental.platform.media.application.mapper.UnitImageMapper;
import propertyrental.platform.media.application.service.UnitImageService;
import propertyrental.platform.media.domain.UnitImageNotFoundException;
import propertyrental.platform.media.domain.UnitImageOrderTakenException;
import propertyrental.platform.media.domain.UnitImageRentalUnitNotFoundException;
import propertyrental.platform.media.infrastructure.persistence.entity.UnitImageEntity;
import propertyrental.platform.media.infrastructure.persistence.repository.UnitImageRepository;

class UnitImageServiceTest {

    private static final UUID UNIT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID IMAGE_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final String URL = "https://example.com/a.jpg";

    private final UnitImageRepository imageRepository = mock(UnitImageRepository.class);
    private final RentalUnitRepository rentalUnitRepository = mock(RentalUnitRepository.class);
    private final UnitImageService service =
            new UnitImageService(imageRepository, rentalUnitRepository, new UnitImageMapper());

    private UnitImageEntity image(UUID id, String url, String altText, int order) {
        UnitImageEntity entity = new UnitImageEntity();
        entity.setId(id);
        entity.setRentalUnitId(UNIT_ID);
        entity.setImageUrl(url);
        entity.setAltText(altText);
        entity.setDisplayOrder(order);

        return entity;
    }

    // ---- list ----
    @Test
    void getImagesReturnsImagesInDisplayOrder() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);
        when(imageRepository.findByRentalUnitIdOrderByDisplayOrderAsc(UNIT_ID))
                .thenReturn(List.of(image(IMAGE_ID, URL, "Bedroom", 1)));

        assertThat(service.getImages(UNIT_ID))
                .containsExactly(new UnitImageResponse(IMAGE_ID, UNIT_ID, URL, "Bedroom", 1));
    }

    @Test
    void getImagesThrowsWhenRentalUnitDoesNotExist() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.getImages(UNIT_ID))
                .isInstanceOf(UnitImageRentalUnitNotFoundException.class);
    }

    // ---- add ----
    @Test
    void addSavesAndReturnsNewImage() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);
        when(imageRepository.save(any(UnitImageEntity.class))).thenAnswer(invocation -> {
            UnitImageEntity saved = invocation.getArgument(0);
            saved.setId(IMAGE_ID);

            return saved;
        });

        UnitImageResponse response =
                service.addImage(UNIT_ID, new CreateUnitImageRequest(URL, "Bedroom", 1));

        assertThat(response).isEqualTo(new UnitImageResponse(IMAGE_ID, UNIT_ID, URL, "Bedroom", 1));
    }

    @Test
    void addThrowsWhenRentalUnitDoesNotExist() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.addImage(UNIT_ID, new CreateUnitImageRequest(URL, null, 1)))
                .isInstanceOf(UnitImageRentalUnitNotFoundException.class);
        verify(imageRepository, never()).save(any());
    }

    @Test
    void addThrowsWhenDisplayOrderIsTaken() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);
        when(imageRepository.existsByRentalUnitIdAndDisplayOrder(UNIT_ID, 1)).thenReturn(true);

        assertThatThrownBy(() -> service.addImage(UNIT_ID, new CreateUnitImageRequest(URL, null, 1)))
                .isInstanceOf(UnitImageOrderTakenException.class);
        verify(imageRepository, never()).save(any());
    }

    // ---- update ----
    @Test
    void updateSavesAndReturnsUpdatedImage() {
        UnitImageEntity entity = image(IMAGE_ID, URL, "Bedroom", 1);
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);
        when(imageRepository.findByIdAndRentalUnitId(IMAGE_ID, UNIT_ID)).thenReturn(Optional.of(entity));
        when(imageRepository.save(entity)).thenReturn(entity);

        UnitImageResponse response = service.updateImage(
                UNIT_ID, IMAGE_ID, new UpdateUnitImageRequest(URL, "Kitchen", 2));

        assertThat(response).isEqualTo(new UnitImageResponse(IMAGE_ID, UNIT_ID, URL, "Kitchen", 2));
    }

    @Test
    void updateThrowsWhenRentalUnitDoesNotExist() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.updateImage(
                UNIT_ID, IMAGE_ID, new UpdateUnitImageRequest(URL, null, 1)))
                .isInstanceOf(UnitImageRentalUnitNotFoundException.class);
        verify(imageRepository, never()).save(any());
    }

    @Test
    void updateThrowsWhenImageDoesNotBelongToTheRentalUnit() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);
        when(imageRepository.findByIdAndRentalUnitId(IMAGE_ID, UNIT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateImage(
                UNIT_ID, IMAGE_ID, new UpdateUnitImageRequest(URL, null, 1)))
                .isInstanceOf(UnitImageNotFoundException.class);
        verify(imageRepository, never()).save(any());
    }

    @Test
    void updateThrowsWhenDisplayOrderBelongsToAnotherImage() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);
        when(imageRepository.findByIdAndRentalUnitId(IMAGE_ID, UNIT_ID))
                .thenReturn(Optional.of(image(IMAGE_ID, URL, "Bedroom", 1)));
        when(imageRepository.existsByRentalUnitIdAndDisplayOrderAndIdNot(UNIT_ID, 2, IMAGE_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.updateImage(
                UNIT_ID, IMAGE_ID, new UpdateUnitImageRequest(URL, null, 2)))
                .isInstanceOf(UnitImageOrderTakenException.class);
        verify(imageRepository, never()).save(any());
    }

    // ---- delete ----
    @Test
    void deleteRemovesExistingImage() {
        UnitImageEntity entity = image(IMAGE_ID, URL, "Bedroom", 1);
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);
        when(imageRepository.findByIdAndRentalUnitId(IMAGE_ID, UNIT_ID)).thenReturn(Optional.of(entity));

        service.deleteImage(UNIT_ID, IMAGE_ID);

        verify(imageRepository).delete(entity);
    }

    @Test
    void deleteThrowsWhenRentalUnitDoesNotExist() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.deleteImage(UNIT_ID, IMAGE_ID))
                .isInstanceOf(UnitImageRentalUnitNotFoundException.class);
        verify(imageRepository, never()).delete(any());
    }

    @Test
    void deleteThrowsWhenImageDoesNotBelongToTheRentalUnit() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);
        when(imageRepository.findByIdAndRentalUnitId(IMAGE_ID, UNIT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteImage(UNIT_ID, IMAGE_ID))
                .isInstanceOf(UnitImageNotFoundException.class);
        verify(imageRepository, never()).delete(any());
    }
}
