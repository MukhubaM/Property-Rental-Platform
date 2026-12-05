package propertyrental.platform.listing.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import propertyrental.platform.identity.infrastructure.persistence.repository.UserRepository;
import propertyrental.platform.listing.api.dto.request.CreatePropertyRequest;
import propertyrental.platform.listing.api.dto.response.PropertyResponse;
import propertyrental.platform.listing.application.mapper.PropertyMapper;
import propertyrental.platform.listing.application.service.PropertyService;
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

class PropertyServiceTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID PROPERTY_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final Long DRAFT_ID = 1L;

    private final PropertyRepository propertyRepository = mock(PropertyRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final PropertyTypeRepository propertyTypeRepository = mock(PropertyTypeRepository.class);
    private final ListingStatusRepository listingStatusRepository = mock(ListingStatusRepository.class);
    private final ProvinceRepository provinceRepository = mock(ProvinceRepository.class);
    private final CityRepository cityRepository = mock(CityRepository.class);
    private final SuburbRepository suburbRepository = mock(SuburbRepository.class);

    private final PropertyService service = new PropertyService(
            propertyRepository, userRepository, propertyTypeRepository, listingStatusRepository,
            provinceRepository, cityRepository, suburbRepository, new PropertyMapper());

    private CreatePropertyRequest request(Long suburbId) {

        return new CreatePropertyRequest(OWNER_ID, 1L, 3L, 5L, suburbId, "Sunny flat",
                "Two rooms near the taxi rank", "12 Church Street", "0699",
                new BigDecimal("-23.904500"), new BigDecimal("29.468900"));
    }

    private CityEntity city(Long id, Long provinceId) {
        CityEntity city = new CityEntity();
        city.setId(id);
        city.setProvinceId(provinceId);
        city.setName("Test City");

        return city;
    }

    private SuburbEntity suburb(Long id, Long cityId) {
        SuburbEntity suburb = new SuburbEntity();
        suburb.setId(id);
        suburb.setCityId(cityId);
        suburb.setName("Test Suburb");

        return suburb;
    }

    @BeforeEach
    void happyPath() {
        ListingStatusEntity draft = new ListingStatusEntity();
        draft.setId(DRAFT_ID);
        draft.setCode("DRAFT");
        draft.setName("Draft");

        when(userRepository.existsById(OWNER_ID)).thenReturn(true);
        when(propertyTypeRepository.existsById(1L)).thenReturn(true);
        when(provinceRepository.existsById(3L)).thenReturn(true);
        when(cityRepository.findById(5L)).thenReturn(Optional.of(city(5L, 3L)));
        when(suburbRepository.findById(7L)).thenReturn(Optional.of(suburb(7L, 5L)));
        when(listingStatusRepository.findByCode("DRAFT")).thenReturn(Optional.of(draft));
        when(propertyRepository.save(any(PropertyEntity.class))).thenAnswer(invocation -> {
            PropertyEntity saved = invocation.getArgument(0);
            saved.setId(PROPERTY_ID);

            return saved;
        });
    }

    @Test
    void createSavesAndReturnsNewPropertyAsDraft() {
        PropertyResponse response = service.createProperty(request(7L));

        assertThat(response.id()).isEqualTo(PROPERTY_ID);
        assertThat(response.ownerId()).isEqualTo(OWNER_ID);
        assertThat(response.listingStatusId()).isEqualTo(DRAFT_ID);
        assertThat(response.suburbId()).isEqualTo(7L);
        assertThat(response.title()).isEqualTo("Sunny flat");
    }

    @Test
    void createWorksWithoutASuburb() {
        PropertyResponse response = service.createProperty(request(null));

        assertThat(response.suburbId()).isNull();
        verifyNoInteractions(suburbRepository);
    }

    @Test
    void createThrowsWhenOwnerDoesNotExist() {
        when(userRepository.existsById(OWNER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.createProperty(request(7L)))
                .isInstanceOf(PropertyReferenceNotFoundException.class)
                .hasMessageContaining("ownerId");
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void createThrowsWhenPropertyTypeDoesNotExist() {
        when(propertyTypeRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> service.createProperty(request(7L)))
                .isInstanceOf(PropertyReferenceNotFoundException.class)
                .hasMessageContaining("propertyTypeId");
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void createThrowsWhenProvinceDoesNotExist() {
        when(provinceRepository.existsById(3L)).thenReturn(false);

        assertThatThrownBy(() -> service.createProperty(request(7L)))
                .isInstanceOf(PropertyReferenceNotFoundException.class)
                .hasMessageContaining("provinceId");
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void createThrowsWhenCityDoesNotExist() {
        when(cityRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createProperty(request(7L)))
                .isInstanceOf(PropertyReferenceNotFoundException.class)
                .hasMessageContaining("cityId");
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void createThrowsWhenCityIsNotInTheProvince() {
        when(cityRepository.findById(5L)).thenReturn(Optional.of(city(5L, 99L)));

        assertThatThrownBy(() -> service.createProperty(request(7L)))
                .isInstanceOf(PropertyLocationMismatchException.class)
                .hasMessageContaining("City");
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void createThrowsWhenSuburbDoesNotExist() {
        when(suburbRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createProperty(request(7L)))
                .isInstanceOf(PropertyReferenceNotFoundException.class)
                .hasMessageContaining("suburbId");
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void createThrowsWhenSuburbIsNotInTheCity() {
        when(suburbRepository.findById(7L)).thenReturn(Optional.of(suburb(7L, 99L)));

        assertThatThrownBy(() -> service.createProperty(request(7L)))
                .isInstanceOf(PropertyLocationMismatchException.class)
                .hasMessageContaining("Suburb");
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void createThrowsWhenTheDraftStatusIsMissing() {
        when(listingStatusRepository.findByCode("DRAFT")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createProperty(request(7L)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DRAFT");
        verify(propertyRepository, never()).save(any());
    }

    // ---- get by id ----
    @Test
    void getByIdReturnsTheProperty() {
        PropertyEntity entity = new PropertyEntity();
        entity.setId(PROPERTY_ID);
        entity.setOwnerId(OWNER_ID);
        entity.setPropertyTypeId(1L);
        entity.setListingStatusId(DRAFT_ID);
        entity.setProvinceId(3L);
        entity.setCityId(5L);
        entity.setTitle("Sunny flat");
        entity.setDescription("Two rooms near the taxi rank");
        entity.setStreetAddress("12 Church Street");
        entity.setPostalCode("0699");
        entity.setLatitude(new BigDecimal("-23.904500"));
        entity.setLongitude(new BigDecimal("29.468900"));
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(entity));

        PropertyResponse response = service.getPropertyById(PROPERTY_ID);

        assertThat(response.id()).isEqualTo(PROPERTY_ID);
        assertThat(response.ownerId()).isEqualTo(OWNER_ID);
        assertThat(response.title()).isEqualTo("Sunny flat");
        assertThat(response.suburbId()).isNull();
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getPropertyById(PROPERTY_ID))
                .isInstanceOf(PropertyNotFoundException.class)
                .hasMessageContaining(PROPERTY_ID.toString());
    }
}