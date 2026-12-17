package propertyrental.platform.listing.application;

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

import org.mockito.ArgumentCaptor;

import propertyrental.platform.listing.api.dto.request.SetUnitFacilitiesRequest;
import propertyrental.platform.listing.api.dto.response.FacilityResponse;
import propertyrental.platform.listing.application.mapper.FacilityMapper;
import propertyrental.platform.listing.application.service.UnitFacilityService;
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

class UnitFacilityServiceTest {

    private static final UUID UNIT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    private final UnitFacilityRepository linkRepository = mock(UnitFacilityRepository.class);
    private final RentalUnitRepository rentalUnitRepository = mock(RentalUnitRepository.class);
    private final FacilityRepository facilityRepository = mock(FacilityRepository.class);
    private final UnitFacilityService service = new UnitFacilityService(
            linkRepository, rentalUnitRepository, facilityRepository, new FacilityMapper());

    private FacilityEntity facility(Long id, String code, String name) {
        FacilityEntity entity = new FacilityEntity();
        entity.setId(id);
        entity.setCode(code);
        entity.setName(name);

        return entity;
    }

    private UnitFacilityEntity link(Long facilityId) {

        return new UnitFacilityEntity(new UnitFacilityId(UNIT_ID, facilityId));
    }

    private void unitExists() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);
    }

    // ---- list ----
    @Test
    void getFacilitiesReturnsFacilitiesSortedByName() {
        unitExists();
        when(linkRepository.findByIdRentalUnitId(UNIT_ID)).thenReturn(List.of(link(1L), link(2L)));
        when(facilityRepository.findAllById(any()))
                .thenReturn(List.of(facility(2L, "WIFI", "Wi-Fi"), facility(1L, "CCTV", "CCTV")));

        assertThat(service.getFacilities(UNIT_ID)).containsExactly(
                new FacilityResponse(1L, "CCTV", "CCTV"),
                new FacilityResponse(2L, "WIFI", "Wi-Fi"));
    }

    @Test
    void getFacilitiesReturnsEmptyListWhenNoneAttached() {
        unitExists();
        when(linkRepository.findByIdRentalUnitId(UNIT_ID)).thenReturn(List.of());

        assertThat(service.getFacilities(UNIT_ID)).isEmpty();
    }

    @Test
    void getFacilitiesThrowsWhenRentalUnitDoesNotExist() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.getFacilities(UNIT_ID))
                .isInstanceOf(UnitFacilityRentalUnitNotFoundException.class);
    }

    // ---- replace ----
    @Test
    void replaceAddsNewAndRemovesOldFacilities() {
        unitExists();
        when(linkRepository.findByIdRentalUnitId(UNIT_ID)).thenReturn(List.of(link(1L), link(2L)));
        when(facilityRepository.findAllById(any()))
                .thenReturn(List.of(facility(2L, "WIFI", "Wi-Fi"), facility(3L, "CCTV", "CCTV")));

        List<FacilityResponse> result =
                service.replaceFacilities(UNIT_ID, new SetUnitFacilitiesRequest(List.of(2L, 3L)));

        assertThat(result).containsExactly(
                new FacilityResponse(3L, "CCTV", "CCTV"),
                new FacilityResponse(2L, "WIFI", "Wi-Fi"));
        verify(linkRepository).deleteById(new UnitFacilityId(UNIT_ID, 1L));
        verify(linkRepository, never()).deleteById(new UnitFacilityId(UNIT_ID, 2L));
        ArgumentCaptor<UnitFacilityEntity> saved = ArgumentCaptor.forClass(UnitFacilityEntity.class);
        verify(linkRepository).save(saved.capture());
        assertThat(saved.getValue().getId()).isEqualTo(new UnitFacilityId(UNIT_ID, 3L));
    }

    @Test
    void replaceWithAnEmptyListRemovesEverything() {
        unitExists();
        when(linkRepository.findByIdRentalUnitId(UNIT_ID)).thenReturn(List.of(link(1L)));
        when(facilityRepository.findAllById(any())).thenReturn(List.of());

        List<FacilityResponse> result =
                service.replaceFacilities(UNIT_ID, new SetUnitFacilitiesRequest(List.of()));

        assertThat(result).isEmpty();
        verify(linkRepository).deleteById(new UnitFacilityId(UNIT_ID, 1L));
        verify(linkRepository, never()).save(any());
    }

    @Test
    void replaceThrowsOnDuplicateIds() {
        unitExists();

        assertThatThrownBy(() -> service.replaceFacilities(
                UNIT_ID, new SetUnitFacilitiesRequest(List.of(1L, 1L))))
                .isInstanceOf(UnitFacilityDuplicateIdsException.class);
        verify(linkRepository, never()).save(any());
        verify(linkRepository, never()).deleteById(any());
    }

    @Test
    void replaceThrowsWhenAFacilityDoesNotExist() {
        unitExists();
        when(facilityRepository.findAllById(any())).thenReturn(List.of(facility(1L, "CCTV", "CCTV")));

        assertThatThrownBy(() -> service.replaceFacilities(
                UNIT_ID, new SetUnitFacilitiesRequest(List.of(1L, 9L))))
                .isInstanceOf(FacilityNotFoundException.class)
                .hasMessageContaining("9");
        verify(linkRepository, never()).save(any());
        verify(linkRepository, never()).deleteById(any());
    }

    @Test
    void replaceThrowsWhenRentalUnitDoesNotExist() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.replaceFacilities(
                UNIT_ID, new SetUnitFacilitiesRequest(List.of(1L))))
                .isInstanceOf(UnitFacilityRentalUnitNotFoundException.class);
        verify(linkRepository, never()).save(any());
    }

    // ---- add ----
    @Test
    void addAttachesTheFacility() {
        unitExists();
        when(facilityRepository.findById(1L)).thenReturn(Optional.of(facility(1L, "CCTV", "CCTV")));
        when(linkRepository.existsById(new UnitFacilityId(UNIT_ID, 1L))).thenReturn(false);

        FacilityResponse response = service.addFacility(UNIT_ID, 1L);

        assertThat(response).isEqualTo(new FacilityResponse(1L, "CCTV", "CCTV"));
        ArgumentCaptor<UnitFacilityEntity> saved = ArgumentCaptor.forClass(UnitFacilityEntity.class);
        verify(linkRepository).save(saved.capture());
        assertThat(saved.getValue().getId()).isEqualTo(new UnitFacilityId(UNIT_ID, 1L));
    }

    @Test
    void addThrowsWhenAlreadyAttached() {
        unitExists();
        when(facilityRepository.findById(1L)).thenReturn(Optional.of(facility(1L, "CCTV", "CCTV")));
        when(linkRepository.existsById(new UnitFacilityId(UNIT_ID, 1L))).thenReturn(true);

        assertThatThrownBy(() -> service.addFacility(UNIT_ID, 1L))
                .isInstanceOf(UnitFacilityAlreadyExistsException.class);
        verify(linkRepository, never()).save(any());
    }

    @Test
    void addThrowsWhenFacilityDoesNotExist() {
        unitExists();
        when(facilityRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addFacility(UNIT_ID, 9L))
                .isInstanceOf(FacilityNotFoundException.class);
        verify(linkRepository, never()).save(any());
    }

    @Test
    void addThrowsWhenRentalUnitDoesNotExist() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.addFacility(UNIT_ID, 1L))
                .isInstanceOf(UnitFacilityRentalUnitNotFoundException.class);
        verify(linkRepository, never()).save(any());
    }

    // ---- remove ----
    @Test
    void removeDetachesTheFacility() {
        unitExists();
        when(facilityRepository.existsById(1L)).thenReturn(true);
        when(linkRepository.existsById(new UnitFacilityId(UNIT_ID, 1L))).thenReturn(true);

        service.removeFacility(UNIT_ID, 1L);

        verify(linkRepository).deleteById(new UnitFacilityId(UNIT_ID, 1L));
    }

    @Test
    void removeThrowsWhenNotAttached() {
        unitExists();
        when(facilityRepository.existsById(1L)).thenReturn(true);
        when(linkRepository.existsById(new UnitFacilityId(UNIT_ID, 1L))).thenReturn(false);

        assertThatThrownBy(() -> service.removeFacility(UNIT_ID, 1L))
                .isInstanceOf(UnitFacilityNotAttachedException.class);
        verify(linkRepository, never()).deleteById(any());
    }

    @Test
    void removeThrowsWhenFacilityDoesNotExist() {
        unitExists();
        when(facilityRepository.existsById(9L)).thenReturn(false);

        assertThatThrownBy(() -> service.removeFacility(UNIT_ID, 9L))
                .isInstanceOf(FacilityNotFoundException.class);
        verify(linkRepository, never()).deleteById(any());
    }

    @Test
    void removeThrowsWhenRentalUnitDoesNotExist() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.removeFacility(UNIT_ID, 1L))
                .isInstanceOf(UnitFacilityRentalUnitNotFoundException.class);
        verify(linkRepository, never()).deleteById(any());
    }
}
