package propertyrental.platform.listing.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.doThrow;
import static org.mockito.ArgumentMatchers.any;

import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.dao.DataIntegrityViolationException;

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
import propertyrental.platform.listing.domain.InvalidPropertyPageRequestException;
import propertyrental.platform.shared.PageResponse;
import propertyrental.platform.listing.api.dto.request.UpdatePropertyRequest;
import propertyrental.platform.listing.infrastructure.persistence.repository.RentalUnitRepository;
import propertyrental.platform.listing.domain.PropertyInUseException;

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

    private final RentalUnitRepository rentalUnitRepository = mock(RentalUnitRepository.class);

    private final PropertyService service = new PropertyService(
            propertyRepository, userRepository, propertyTypeRepository, listingStatusRepository,
            provinceRepository, cityRepository, suburbRepository, rentalUnitRepository, new PropertyMapper());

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

    // ---- list: shared fixtures ----

    private static final Long PUBLISHED_ID = 2L;

    @SuppressWarnings("unchecked")
    private final Root<PropertyEntity> root = mock(Root.class);
    private final CriteriaQuery<?> criteriaQuery = mock(CriteriaQuery.class);
    private final CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
    private final Map<String, Path<Object>> paths = new HashMap<>();

    // Stand-ins for the JPA criteria objects, so the filters can be checked without a database
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void prepareCriteria() {
        for (String name : List.of("provinceId", "cityId", "suburbId", "propertyTypeId", "listingStatusId", "ownerId")) {
            Path<Object> path = mock(Path.class);
            paths.put(name, path);
            doReturn(path).when(root).get(name);
        }
        when(criteriaBuilder.equal(any(Expression.class), any(Object.class))).thenReturn(mock(Predicate.class));
    }

    private void publishedStatusExists() {
        ListingStatusEntity published = new ListingStatusEntity();
        published.setId(PUBLISHED_ID);
        published.setCode("PUBLISHED");
        published.setName("Published");
        when(listingStatusRepository.findByCode("PUBLISHED")).thenReturn(Optional.of(published));
    }

    private PropertyEntity listedProperty() {
        PropertyEntity entity = new PropertyEntity();
        entity.setId(PROPERTY_ID);
        entity.setOwnerId(OWNER_ID);
        entity.setPropertyTypeId(1L);
        entity.setListingStatusId(PUBLISHED_ID);
        entity.setProvinceId(3L);
        entity.setCityId(5L);
        entity.setTitle("Sunny flat");
        entity.setDescription("Two rooms near the taxi rank");
        entity.setStreetAddress("12 Church Street");
        entity.setPostalCode("0699");
        entity.setLatitude(new BigDecimal("-23.904500"));
        entity.setLongitude(new BigDecimal("29.468900"));
        return entity;
    }

    private void repositoryReturnsOneProperty() {
        when(propertyRepository.findAll(ArgumentMatchers.<Specification<PropertyEntity>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(listedProperty()), PageRequest.of(0, 20), 1));
    }

    // Runs the specification the service passed to the repository against the stand-in criteria objects
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void applyCapturedSpecification() {
        ArgumentCaptor<Specification> captor = ArgumentCaptor.forClass(Specification.class);
        verify(propertyRepository).findAll(captor.capture(), any(Pageable.class));
        captor.getValue().toPredicate(root, criteriaQuery, criteriaBuilder);
    }

    private void verifyEqual(String field, Object value) {
        verify(criteriaBuilder).equal(paths.get(field), value);
    }

// ---- list ----
    @Test
    void listReturnsAPageNewestFirst() {
        publishedStatusExists();
        repositoryReturnsOneProperty();

        PageResponse<PropertyResponse> page = service.getProperties(0, 20, null, null, null, null, null, null);

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().get(0).id()).isEqualTo(PROPERTY_ID);
        assertThat(page.page()).isEqualTo(0);
        assertThat(page.size()).isEqualTo(20);
        assertThat(page.totalElements()).isEqualTo(1L);
        assertThat(page.totalPages()).isEqualTo(1);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(propertyRepository).findAll(ArgumentMatchers.<Specification<PropertyEntity>>any(), captor.capture());
        assertThat(captor.getValue().getSort().getOrderFor("createdAt").getDirection())
                .isEqualTo(Sort.Direction.DESC);
        assertThat(captor.getValue().getSort().getOrderFor("id")).isNotNull();
    }

    @Test
    void listDefaultsToPublishedProperties() {
        prepareCriteria();
        publishedStatusExists();
        repositoryReturnsOneProperty();

        service.getProperties(0, 20, null, null, null, null, null, null);

        applyCapturedSpecification();
        verifyEqual("listingStatusId", PUBLISHED_ID);
    }

    @Test
    void listUsesTheGivenListingStatusAndSkipsTheDefaultLookup() {
        prepareCriteria();
        repositoryReturnsOneProperty();

        service.getProperties(0, 20, null, null, null, null, DRAFT_ID, null);

        verify(listingStatusRepository, never()).findByCode("PUBLISHED");
        applyCapturedSpecification();
        verifyEqual("listingStatusId", DRAFT_ID);
    }

    @Test
    void listAppliesEveryFilter() {
        prepareCriteria();
        repositoryReturnsOneProperty();

        service.getProperties(0, 20, 3L, 5L, 7L, 1L, DRAFT_ID, OWNER_ID);

        applyCapturedSpecification();
        verifyEqual("provinceId", 3L);
        verifyEqual("cityId", 5L);
        verifyEqual("suburbId", 7L);
        verifyEqual("propertyTypeId", 1L);
        verifyEqual("listingStatusId", DRAFT_ID);
        verifyEqual("ownerId", OWNER_ID);
    }

    @Test
    void listWithNoFiltersOnlyRestrictsTheStatus() {
        prepareCriteria();
        publishedStatusExists();
        repositoryReturnsOneProperty();

        service.getProperties(0, 20, null, null, null, null, null, null);

        applyCapturedSpecification();
        verify(criteriaBuilder, times(1)).equal(any(Expression.class), any(Object.class));
    }

    @Test
    void listThrowsWhenThePublishedStatusIsMissing() {
        when(listingStatusRepository.findByCode("PUBLISHED")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getProperties(0, 20, null, null, null, null, null, null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PUBLISHED");
        verify(propertyRepository, never())
                .findAll(ArgumentMatchers.<Specification<PropertyEntity>>any(), any(Pageable.class));
    }

    @Test
    void listRejectsANegativePage() {
        assertThatThrownBy(() -> service.getProperties(-1, 20, null, null, null, null, null, null))
                .isInstanceOf(InvalidPropertyPageRequestException.class);
    }

    @Test
    void listRejectsASizeOfZero() {
        assertThatThrownBy(() -> service.getProperties(0, 0, null, null, null, null, null, null))
                .isInstanceOf(InvalidPropertyPageRequestException.class);
    }

    @Test
    void listRejectsASizeAboveTheMaximum() {
        assertThatThrownBy(() -> service.getProperties(0, 101, null, null, null, null, null, null))
                .isInstanceOf(InvalidPropertyPageRequestException.class);
    }

    // ---- update ----
    private PropertyEntity storedProperty() {
        PropertyEntity entity = new PropertyEntity();
        entity.setId(PROPERTY_ID);
        entity.setOwnerId(OWNER_ID);
        entity.setPropertyTypeId(1L);
        entity.setListingStatusId(DRAFT_ID);
        entity.setProvinceId(3L);
        entity.setCityId(5L);
        entity.setSuburbId(7L);
        entity.setTitle("Sunny flat");
        entity.setDescription("Two rooms near the taxi rank");
        entity.setStreetAddress("12 Church Street");
        entity.setPostalCode("0699");
        entity.setLatitude(new BigDecimal("-23.904500"));
        entity.setLongitude(new BigDecimal("29.468900"));
        return entity;
    }

    private UpdatePropertyRequest updateRequest(Long suburbId, Long listingStatusId) {
        return new UpdatePropertyRequest(1L, listingStatusId, 3L, 5L, suburbId, "Sunny flat 2",
                "Three rooms near the taxi rank", "14 Church Street", "0700",
                new BigDecimal("-23.900000"), new BigDecimal("29.400000"));
    }

    private void propertyAndStatusExist() {
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(storedProperty()));
        when(listingStatusRepository.existsById(2L)).thenReturn(true);
    }

    @Test
    void updateSavesTheNewValuesAndKeepsTheOwner() {
        propertyAndStatusExist();

        PropertyResponse response = service.updateProperty(PROPERTY_ID, updateRequest(7L, 2L));

        assertThat(response.id()).isEqualTo(PROPERTY_ID);
        assertThat(response.ownerId()).isEqualTo(OWNER_ID);
        assertThat(response.listingStatusId()).isEqualTo(2L);
        assertThat(response.title()).isEqualTo("Sunny flat 2");
        assertThat(response.streetAddress()).isEqualTo("14 Church Street");
        assertThat(response.suburbId()).isEqualTo(7L);
        verifyNoInteractions(userRepository);
    }

    @Test
    void updateWorksWithoutASuburb() {
        propertyAndStatusExist();

        PropertyResponse response = service.updateProperty(PROPERTY_ID, updateRequest(null, 2L));

        assertThat(response.suburbId()).isNull();
        verifyNoInteractions(suburbRepository);
    }

    @Test
    void updateThrowsWhenThePropertyDoesNotExist() {
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateProperty(PROPERTY_ID, updateRequest(7L, 2L)))
                .isInstanceOf(PropertyNotFoundException.class)
                .hasMessageContaining(PROPERTY_ID.toString());
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void updateThrowsWhenThePropertyTypeDoesNotExist() {
        propertyAndStatusExist();
        when(propertyTypeRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> service.updateProperty(PROPERTY_ID, updateRequest(7L, 2L)))
                .isInstanceOf(PropertyReferenceNotFoundException.class)
                .hasMessageContaining("propertyTypeId");
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void updateThrowsWhenTheListingStatusDoesNotExist() {
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(storedProperty()));
        when(listingStatusRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.updateProperty(PROPERTY_ID, updateRequest(7L, 99L)))
                .isInstanceOf(PropertyReferenceNotFoundException.class)
                .hasMessageContaining("listingStatusId");
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void updateThrowsWhenTheProvinceDoesNotExist() {
        propertyAndStatusExist();
        when(provinceRepository.existsById(3L)).thenReturn(false);

        assertThatThrownBy(() -> service.updateProperty(PROPERTY_ID, updateRequest(7L, 2L)))
                .isInstanceOf(PropertyReferenceNotFoundException.class)
                .hasMessageContaining("provinceId");
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void updateThrowsWhenTheCityDoesNotExist() {
        propertyAndStatusExist();
        when(cityRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateProperty(PROPERTY_ID, updateRequest(7L, 2L)))
                .isInstanceOf(PropertyReferenceNotFoundException.class)
                .hasMessageContaining("cityId");
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void updateThrowsWhenTheCityIsNotInTheProvince() {
        propertyAndStatusExist();
        when(cityRepository.findById(5L)).thenReturn(Optional.of(city(5L, 99L)));

        assertThatThrownBy(() -> service.updateProperty(PROPERTY_ID, updateRequest(7L, 2L)))
                .isInstanceOf(PropertyLocationMismatchException.class)
                .hasMessageContaining("City");
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void updateThrowsWhenTheSuburbDoesNotExist() {
        propertyAndStatusExist();
        when(suburbRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateProperty(PROPERTY_ID, updateRequest(7L, 2L)))
                .isInstanceOf(PropertyReferenceNotFoundException.class)
                .hasMessageContaining("suburbId");
        verify(propertyRepository, never()).save(any());
    }

    @Test
    void updateThrowsWhenTheSuburbIsNotInTheCity() {
        propertyAndStatusExist();
        when(suburbRepository.findById(7L)).thenReturn(Optional.of(suburb(7L, 99L)));

        assertThatThrownBy(() -> service.updateProperty(PROPERTY_ID, updateRequest(7L, 2L)))
                .isInstanceOf(PropertyLocationMismatchException.class)
                .hasMessageContaining("Suburb");
        verify(propertyRepository, never()).save(any());
    }

    // ---- delete ----

    private PropertyEntity deletableProperty() {
        PropertyEntity entity = new PropertyEntity();
        entity.setId(PROPERTY_ID);
        entity.setOwnerId(OWNER_ID);
        entity.setTitle("Temp property");
        return entity;
    }

    @Test
    void deleteRemovesAPropertyThatHasNoRentalUnits() {
        PropertyEntity entity = deletableProperty();
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(entity));
        when(rentalUnitRepository.existsByPropertyId(PROPERTY_ID)).thenReturn(false);

        service.deleteProperty(PROPERTY_ID);

        verify(propertyRepository).delete(entity);
    }

    @Test
    void deleteThrowsWhenThePropertyDoesNotExist() {
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteProperty(PROPERTY_ID))
                .isInstanceOf(PropertyNotFoundException.class)
                .hasMessageContaining(PROPERTY_ID.toString());
        verify(propertyRepository, never()).delete(ArgumentMatchers.<PropertyEntity>any());
    }

    @Test
    void deleteThrowsWhenThePropertyStillHasRentalUnits() {
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(deletableProperty()));
        when(rentalUnitRepository.existsByPropertyId(PROPERTY_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.deleteProperty(PROPERTY_ID))
                .isInstanceOf(PropertyInUseException.class);
        verify(propertyRepository, never()).delete(ArgumentMatchers.<PropertyEntity>any());
    }

    @Test
    void deleteThrowsWhenAForeignKeyBlocksTheDelete() {
        when(propertyRepository.findById(PROPERTY_ID)).thenReturn(Optional.of(deletableProperty()));
        when(rentalUnitRepository.existsByPropertyId(PROPERTY_ID)).thenReturn(false);
        doThrow(new DataIntegrityViolationException("fk_listing_reports_property"))
                .when(propertyRepository).flush();

        assertThatThrownBy(() -> service.deleteProperty(PROPERTY_ID))
                .isInstanceOf(PropertyInUseException.class)
                .hasMessageContaining(PROPERTY_ID.toString());
    }
}