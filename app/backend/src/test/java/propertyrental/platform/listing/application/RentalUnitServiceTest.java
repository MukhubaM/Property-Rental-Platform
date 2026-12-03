package propertyrental.platform.listing.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import propertyrental.platform.listing.api.dto.request.CreateRentalUnitRequest;
import propertyrental.platform.listing.api.dto.request.UpdateRentalUnitRequest;
import propertyrental.platform.listing.api.dto.response.RentalUnitResponse;
import propertyrental.platform.listing.application.mapper.RentalUnitMapper;
import propertyrental.platform.listing.application.service.RentalUnitService;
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

class RentalUnitServiceTest {

    private static final UUID PROPERTY_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID UNIT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final Long AVAILABLE_ID = 1L;
    private static final Long OCCUPIED_ID = 2L;
    private static final BigDecimal RENT = new BigDecimal("2500.00");
    private static final LocalDate FROM = LocalDate.of(2027, 1, 1);

    private final RentalUnitRepository rentalUnitRepository = mock(RentalUnitRepository.class);
    private final PropertyRepository propertyRepository = mock(PropertyRepository.class);
    private final UnitTypeRepository unitTypeRepository = mock(UnitTypeRepository.class);
    private final AvailabilityStatusRepository availabilityStatusRepository = mock(AvailabilityStatusRepository.class);
    private final RentalUnitService service = new RentalUnitService(
            rentalUnitRepository, propertyRepository, unitTypeRepository,
            availabilityStatusRepository, new RentalUnitMapper());

    private RentalUnitEntity unit(UUID id, String name, Long statusId, boolean furnished) {
        RentalUnitEntity entity = new RentalUnitEntity();
        entity.setId(id);
        entity.setPropertyId(PROPERTY_ID);
        entity.setUnitTypeId(1L);
        entity.setAvailabilityStatusId(statusId);
        entity.setName(name);
        entity.setDescription("Sunny room");
        entity.setMonthlyRent(RENT);
        entity.setAvailableFrom(FROM);
        entity.setFurnished(furnished);

        return entity;
    }

    private CreateRentalUnitRequest createRequest(Long statusId, Boolean furnished) {

        return new CreateRentalUnitRequest(1L, statusId, "Room 1", "Sunny room", RENT, FROM, furnished);
    }

    private UpdateRentalUnitRequest updateRequest() {

        return new UpdateRentalUnitRequest(1L, OCCUPIED_ID, "Room 1b", "Quiet room", RENT, FROM, true);
    }

    private void propertyAndTypeExist() {
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(true);
        when(unitTypeRepository.existsById(1L)).thenReturn(true);
    }

    private void saveAssignsTheId() {
        when(rentalUnitRepository.save(any(RentalUnitEntity.class))).thenAnswer(invocation -> {
            RentalUnitEntity saved = invocation.getArgument(0);
            saved.setId(UNIT_ID);

            return saved;
        });
    }

    // ---- create ----
    @Test
    void createUsesTheDefaultsWhenStatusAndFurnishedAreOmitted() {
        propertyAndTypeExist();
        AvailabilityStatusEntity available = new AvailabilityStatusEntity();
        available.setId(AVAILABLE_ID);
        available.setCode("AVAILABLE");
        available.setName("Available");
        when(availabilityStatusRepository.findByCode("AVAILABLE")).thenReturn(Optional.of(available));
        saveAssignsTheId();

        RentalUnitResponse response = service.createRentalUnit(PROPERTY_ID, createRequest(null, null));

        assertThat(response.id()).isEqualTo(UNIT_ID);
        assertThat(response.propertyId()).isEqualTo(PROPERTY_ID);
        assertThat(response.availabilityStatusId()).isEqualTo(AVAILABLE_ID);
        assertThat(response.isFurnished()).isFalse();
        assertThat(response.monthlyRent()).isEqualByComparingTo("2500.00");
    }

    @Test
    void createUsesTheGivenAvailabilityStatusAndFurnishedFlag() {
        propertyAndTypeExist();
        when(availabilityStatusRepository.existsById(OCCUPIED_ID)).thenReturn(true);
        saveAssignsTheId();

        RentalUnitResponse response = service.createRentalUnit(PROPERTY_ID, createRequest(OCCUPIED_ID, true));

        assertThat(response.availabilityStatusId()).isEqualTo(OCCUPIED_ID);
        assertThat(response.isFurnished()).isTrue();
        verify(availabilityStatusRepository, never()).findByCode(any());
    }

    @Test
    void createThrowsWhenThePropertyDoesNotExist() {
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.createRentalUnit(PROPERTY_ID, createRequest(null, null)))
                .isInstanceOf(RentalUnitPropertyNotFoundException.class);
        verify(rentalUnitRepository, never()).save(any());
    }

    @Test
    void createThrowsWhenTheUnitTypeDoesNotExist() {
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(true);
        when(unitTypeRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> service.createRentalUnit(PROPERTY_ID, createRequest(null, null)))
                .isInstanceOf(RentalUnitReferenceNotFoundException.class)
                .hasMessageContaining("unitTypeId");
        verify(rentalUnitRepository, never()).save(any());
    }

    @Test
    void createThrowsWhenTheAvailabilityStatusDoesNotExist() {
        propertyAndTypeExist();
        when(availabilityStatusRepository.existsById(99L)).thenReturn(false);

        assertThatThrownBy(() -> service.createRentalUnit(PROPERTY_ID, createRequest(99L, null)))
                .isInstanceOf(RentalUnitReferenceNotFoundException.class)
                .hasMessageContaining("availabilityStatusId");
        verify(rentalUnitRepository, never()).save(any());
    }

    @Test
    void createThrowsWhenTheDefaultStatusIsMissing() {
        propertyAndTypeExist();
        when(availabilityStatusRepository.findByCode("AVAILABLE")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createRentalUnit(PROPERTY_ID, createRequest(null, null)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("AVAILABLE");
        verify(rentalUnitRepository, never()).save(any());
    }

    // ---- get by id ----
    @Test
    void getByIdReturnsTheUnit() {
        when(rentalUnitRepository.findById(UNIT_ID))
                .thenReturn(Optional.of(unit(UNIT_ID, "Room 1", AVAILABLE_ID, false)));

        RentalUnitResponse response = service.getRentalUnitById(UNIT_ID);

        assertThat(response.id()).isEqualTo(UNIT_ID);
        assertThat(response.name()).isEqualTo("Room 1");
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        when(rentalUnitRepository.findById(UNIT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getRentalUnitById(UNIT_ID))
                .isInstanceOf(RentalUnitNotFoundException.class)
                .hasMessageContaining(UNIT_ID.toString());
    }

    // ---- list for a property ----
    @Test
    void listReturnsAllUnitsOfThePropertyInTheRepositoryOrder() {
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(true);
        when(rentalUnitRepository.findByPropertyIdOrderByNameAsc(PROPERTY_ID)).thenReturn(List.of(
                unit(UNIT_ID, "Another unit", AVAILABLE_ID, true),
                unit(UUID.randomUUID(), "Temp unit", OCCUPIED_ID, false)));

        assertThat(service.getRentalUnits(PROPERTY_ID, null, null))
                .extracting(RentalUnitResponse::name)
                .containsExactly("Another unit", "Temp unit");
    }

    @Test
    void listFiltersByAvailabilityStatus() {
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(true);
        when(rentalUnitRepository.findByPropertyIdOrderByNameAsc(PROPERTY_ID)).thenReturn(List.of(
                unit(UNIT_ID, "Another unit", AVAILABLE_ID, true),
                unit(UUID.randomUUID(), "Temp unit", OCCUPIED_ID, false)));

        assertThat(service.getRentalUnits(PROPERTY_ID, OCCUPIED_ID, null))
                .extracting(RentalUnitResponse::name)
                .containsExactly("Temp unit");
    }

    @Test
    void listFiltersByFurnished() {
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(true);
        when(rentalUnitRepository.findByPropertyIdOrderByNameAsc(PROPERTY_ID)).thenReturn(List.of(
                unit(UNIT_ID, "Another unit", AVAILABLE_ID, true),
                unit(UUID.randomUUID(), "Temp unit", OCCUPIED_ID, false)));

        assertThat(service.getRentalUnits(PROPERTY_ID, null, true))
                .extracting(RentalUnitResponse::name)
                .containsExactly("Another unit");
    }

    @Test
    void listCombinesBothFiltersWithAnd() {
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(true);
        when(rentalUnitRepository.findByPropertyIdOrderByNameAsc(PROPERTY_ID)).thenReturn(List.of(
                unit(UNIT_ID, "Another unit", AVAILABLE_ID, true),
                unit(UUID.randomUUID(), "Temp unit", AVAILABLE_ID, false)));

        assertThat(service.getRentalUnits(PROPERTY_ID, AVAILABLE_ID, false))
                .extracting(RentalUnitResponse::name)
                .containsExactly("Temp unit");
    }

    @Test
    void listReturnsAnEmptyListWhenThePropertyHasNoUnits() {
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(true);
        when(rentalUnitRepository.findByPropertyIdOrderByNameAsc(PROPERTY_ID)).thenReturn(List.of());

        assertThat(service.getRentalUnits(PROPERTY_ID, null, null)).isEmpty();
    }

    @Test
    void listThrowsWhenThePropertyDoesNotExist() {
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.getRentalUnits(PROPERTY_ID, null, null))
                .isInstanceOf(RentalUnitPropertyNotFoundException.class);
    }

    // ---- update ----
    @Test
    void updateSavesAndReturnsTheUpdatedUnit() {
        RentalUnitEntity entity = unit(UNIT_ID, "Room 1", AVAILABLE_ID, false);
        when(rentalUnitRepository.findById(UNIT_ID)).thenReturn(Optional.of(entity));
        when(unitTypeRepository.existsById(1L)).thenReturn(true);
        when(availabilityStatusRepository.existsById(OCCUPIED_ID)).thenReturn(true);
        when(rentalUnitRepository.save(entity)).thenReturn(entity);

        RentalUnitResponse response = service.updateRentalUnit(UNIT_ID, updateRequest());

        assertThat(response.name()).isEqualTo("Room 1b");
        assertThat(response.availabilityStatusId()).isEqualTo(OCCUPIED_ID);
        assertThat(response.isFurnished()).isTrue();
        assertThat(response.propertyId()).isEqualTo(PROPERTY_ID);
    }

    @Test
    void updateThrowsWhenNotFound() {
        when(rentalUnitRepository.findById(UNIT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateRentalUnit(UNIT_ID, updateRequest()))
                .isInstanceOf(RentalUnitNotFoundException.class);
        verify(rentalUnitRepository, never()).save(any());
    }

    @Test
    void updateThrowsWhenTheUnitTypeDoesNotExist() {
        when(rentalUnitRepository.findById(UNIT_ID))
                .thenReturn(Optional.of(unit(UNIT_ID, "Room 1", AVAILABLE_ID, false)));
        when(unitTypeRepository.existsById(1L)).thenReturn(false);

        assertThatThrownBy(() -> service.updateRentalUnit(UNIT_ID, updateRequest()))
                .isInstanceOf(RentalUnitReferenceNotFoundException.class)
                .hasMessageContaining("unitTypeId");
        verify(rentalUnitRepository, never()).save(any());
    }

    @Test
    void updateThrowsWhenTheAvailabilityStatusDoesNotExist() {
        when(rentalUnitRepository.findById(UNIT_ID))
                .thenReturn(Optional.of(unit(UNIT_ID, "Room 1", AVAILABLE_ID, false)));
        when(unitTypeRepository.existsById(1L)).thenReturn(true);
        when(availabilityStatusRepository.existsById(OCCUPIED_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.updateRentalUnit(UNIT_ID, updateRequest()))
                .isInstanceOf(RentalUnitReferenceNotFoundException.class)
                .hasMessageContaining("availabilityStatusId");
        verify(rentalUnitRepository, never()).save(any());
    }

    // ---- delete ----
    @Test
    void deleteRemovesTheUnit() {
        RentalUnitEntity entity = unit(UNIT_ID, "Room 1", AVAILABLE_ID, false);
        when(rentalUnitRepository.findById(UNIT_ID)).thenReturn(Optional.of(entity));

        service.deleteRentalUnit(UNIT_ID);

        verify(rentalUnitRepository).delete(entity);
    }

    @Test
    void deleteThrowsWhenNotFound() {
        when(rentalUnitRepository.findById(UNIT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.deleteRentalUnit(UNIT_ID))
                .isInstanceOf(RentalUnitNotFoundException.class);
        verify(rentalUnitRepository, never()).delete(any());
    }

    @Test
    void deleteThrowsWhenTheUnitIsStillReferenced() {
        when(rentalUnitRepository.findById(UNIT_ID))
                .thenReturn(Optional.of(unit(UNIT_ID, "Room 1", AVAILABLE_ID, false)));
        doThrow(new DataIntegrityViolationException("fk_inquiries_rental_unit"))
                .when(rentalUnitRepository).flush();

        assertThatThrownBy(() -> service.deleteRentalUnit(UNIT_ID))
                .isInstanceOf(RentalUnitInUseException.class)
                .hasMessageContaining(UNIT_ID.toString());
    }
}