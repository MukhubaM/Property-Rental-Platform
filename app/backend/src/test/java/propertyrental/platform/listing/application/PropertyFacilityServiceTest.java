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

import propertyrental.platform.listing.api.dto.request.SetPropertyFacilitiesRequest;
import propertyrental.platform.listing.api.dto.response.FacilityResponse;
import propertyrental.platform.listing.application.mapper.FacilityMapper;
import propertyrental.platform.listing.application.service.PropertyFacilityService;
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

class PropertyFacilityServiceTest {

    private static final UUID PROPERTY_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    private final PropertyFacilityRepository linkRepository = mock(PropertyFacilityRepository.class);
    private final PropertyRepository propertyRepository = mock(PropertyRepository.class);
    private final FacilityRepository facilityRepository = mock(FacilityRepository.class);
    private final PropertyFacilityService service = new PropertyFacilityService(
            linkRepository, propertyRepository, facilityRepository, new FacilityMapper());

    private FacilityEntity facility(Long id, String code, String name) {
        FacilityEntity entity = new FacilityEntity();
        entity.setId(id);
        entity.setCode(code);
        entity.setName(name);

        return entity;
    }

    private PropertyFacilityEntity link(Long facilityId) {

        return new PropertyFacilityEntity(new PropertyFacilityId(PROPERTY_ID, facilityId));
    }

    private void propertyExists() {
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(true);
    }

    // ---- list ----
    @Test
    void getFacilitiesReturnsFacilitiesSortedByName() {
        propertyExists();
        when(linkRepository.findByIdPropertyId(PROPERTY_ID)).thenReturn(List.of(link(1L), link(2L)));
        when(facilityRepository.findAllById(any()))
                .thenReturn(List.of(facility(2L, "WIFI", "Wi-Fi"), facility(1L, "CCTV", "CCTV")));

        assertThat(service.getFacilities(PROPERTY_ID)).containsExactly(
                new FacilityResponse(1L, "CCTV", "CCTV"),
                new FacilityResponse(2L, "WIFI", "Wi-Fi"));
    }

    @Test
    void getFacilitiesReturnsEmptyListWhenNoneAttached() {
        propertyExists();
        when(linkRepository.findByIdPropertyId(PROPERTY_ID)).thenReturn(List.of());

        assertThat(service.getFacilities(PROPERTY_ID)).isEmpty();
    }

    @Test
    void getFacilitiesThrowsWhenPropertyDoesNotExist() {
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.getFacilities(PROPERTY_ID))
                .isInstanceOf(PropertyFacilityPropertyNotFoundException.class);
    }

    // ---- replace ----
    @Test
    void replaceAddsNewAndRemovesOldFacilities() {
        propertyExists();
        when(linkRepository.findByIdPropertyId(PROPERTY_ID)).thenReturn(List.of(link(1L), link(2L)));
        when(facilityRepository.findAllById(any()))
                .thenReturn(List.of(facility(2L, "WIFI", "Wi-Fi"), facility(3L, "CCTV", "CCTV")));

        List<FacilityResponse> result =
                service.replaceFacilities(PROPERTY_ID, new SetPropertyFacilitiesRequest(List.of(2L, 3L)));

        assertThat(result).containsExactly(
                new FacilityResponse(3L, "CCTV", "CCTV"),
                new FacilityResponse(2L, "WIFI", "Wi-Fi"));
        verify(linkRepository).deleteById(new PropertyFacilityId(PROPERTY_ID, 1L));
        verify(linkRepository, never()).deleteById(new PropertyFacilityId(PROPERTY_ID, 2L));
        ArgumentCaptor<PropertyFacilityEntity> saved = ArgumentCaptor.forClass(PropertyFacilityEntity.class);
        verify(linkRepository).save(saved.capture());
        assertThat(saved.getValue().getId()).isEqualTo(new PropertyFacilityId(PROPERTY_ID, 3L));
    }

    @Test
    void replaceWithAnEmptyListRemovesEverything() {
        propertyExists();
        when(linkRepository.findByIdPropertyId(PROPERTY_ID)).thenReturn(List.of(link(1L)));
        when(facilityRepository.findAllById(any())).thenReturn(List.of());

        List<FacilityResponse> result =
                service.replaceFacilities(PROPERTY_ID, new SetPropertyFacilitiesRequest(List.of()));

        assertThat(result).isEmpty();
        verify(linkRepository).deleteById(new PropertyFacilityId(PROPERTY_ID, 1L));
        verify(linkRepository, never()).save(any());
    }

    @Test
    void replaceThrowsOnDuplicateIds() {
        propertyExists();

        assertThatThrownBy(() -> service.replaceFacilities(
                PROPERTY_ID, new SetPropertyFacilitiesRequest(List.of(1L, 1L))))
                .isInstanceOf(PropertyFacilityDuplicateIdsException.class);
        verify(linkRepository, never()).save(any());
        verify(linkRepository, never()).deleteById(any());
    }

    @Test
    void replaceThrowsWhenAFacilityDoesNotExist() {
        propertyExists();
        when(facilityRepository.findAllById(any())).thenReturn(List.of(facility(1L, "CCTV", "CCTV")));

        assertThatThrownBy(() -> service.replaceFacilities(
                PROPERTY_ID, new SetPropertyFacilitiesRequest(List.of(1L, 9L))))
                .isInstanceOf(FacilityNotFoundException.class)
                .hasMessageContaining("9");
        verify(linkRepository, never()).save(any());
        verify(linkRepository, never()).deleteById(any());
    }

    @Test
    void replaceThrowsWhenPropertyDoesNotExist() {
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.replaceFacilities(
                PROPERTY_ID, new SetPropertyFacilitiesRequest(List.of(1L))))
                .isInstanceOf(PropertyFacilityPropertyNotFoundException.class);
        verify(linkRepository, never()).save(any());
    }

    // ---- add ----
    @Test
    void addAttachesTheFacility() {
        propertyExists();
        when(facilityRepository.findById(1L)).thenReturn(Optional.of(facility(1L, "CCTV", "CCTV")));
        when(linkRepository.existsById(new PropertyFacilityId(PROPERTY_ID, 1L))).thenReturn(false);

        FacilityResponse response = service.addFacility(PROPERTY_ID, 1L);

        assertThat(response).isEqualTo(new FacilityResponse(1L, "CCTV", "CCTV"));
        ArgumentCaptor<PropertyFacilityEntity> saved = ArgumentCaptor.forClass(PropertyFacilityEntity.class);
        verify(linkRepository).save(saved.capture());
        assertThat(saved.getValue().getId()).isEqualTo(new PropertyFacilityId(PROPERTY_ID, 1L));
    }

    @Test
    void addThrowsWhenAlreadyAttached() {
        propertyExists();
        when(facilityRepository.findById(1L)).thenReturn(Optional.of(facility(1L, "CCTV", "CCTV")));
        when(linkRepository.existsById(new PropertyFacilityId(PROPERTY_ID, 1L))).thenReturn(true);

        assertThatThrownBy(() -> service.addFacility(PROPERTY_ID, 1L))
                .isInstanceOf(PropertyFacilityAlreadyExistsException.class);
        verify(linkRepository, never()).save(any());
    }

    @Test
    void addThrowsWhenFacilityDoesNotExist() {
        propertyExists();
        when(facilityRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addFacility(PROPERTY_ID, 9L))
                .isInstanceOf(FacilityNotFoundException.class);
        verify(linkRepository, never()).save(any());
    }

    @Test
    void addThrowsWhenPropertyDoesNotExist() {
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.addFacility(PROPERTY_ID, 1L))
                .isInstanceOf(PropertyFacilityPropertyNotFoundException.class);
        verify(linkRepository, never()).save(any());
    }

    // ---- remove ----
    @Test
    void removeDetachesTheFacility() {
        propertyExists();
        when(facilityRepository.existsById(1L)).thenReturn(true);
        when(linkRepository.existsById(new PropertyFacilityId(PROPERTY_ID, 1L))).thenReturn(true);

        service.removeFacility(PROPERTY_ID, 1L);

        verify(linkRepository).deleteById(new PropertyFacilityId(PROPERTY_ID, 1L));
    }

    @Test
    void removeThrowsWhenNotAttached() {
        propertyExists();
        when(facilityRepository.existsById(1L)).thenReturn(true);
        when(linkRepository.existsById(new PropertyFacilityId(PROPERTY_ID, 1L))).thenReturn(false);

        assertThatThrownBy(() -> service.removeFacility(PROPERTY_ID, 1L))
                .isInstanceOf(PropertyFacilityNotAttachedException.class);
        verify(linkRepository, never()).deleteById(any());
    }

    @Test
    void removeThrowsWhenFacilityDoesNotExist() {
        propertyExists();
        when(facilityRepository.existsById(9L)).thenReturn(false);

        assertThatThrownBy(() -> service.removeFacility(PROPERTY_ID, 9L))
                .isInstanceOf(FacilityNotFoundException.class);
        verify(linkRepository, never()).deleteById(any());
    }

    @Test
    void removeThrowsWhenPropertyDoesNotExist() {
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.removeFacility(PROPERTY_ID, 1L))
                .isInstanceOf(PropertyFacilityPropertyNotFoundException.class);
        verify(linkRepository, never()).deleteById(any());
    }
}
