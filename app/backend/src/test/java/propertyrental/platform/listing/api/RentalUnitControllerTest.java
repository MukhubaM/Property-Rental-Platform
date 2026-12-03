package propertyrental.platform.listing.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import propertyrental.platform.listing.api.controller.RentalUnitController;
import propertyrental.platform.listing.api.dto.request.CreateRentalUnitRequest;
import propertyrental.platform.listing.api.dto.request.UpdateRentalUnitRequest;
import propertyrental.platform.listing.api.dto.response.RentalUnitResponse;
import propertyrental.platform.listing.application.service.RentalUnitService;
import propertyrental.platform.listing.domain.RentalUnitInUseException;
import propertyrental.platform.listing.domain.RentalUnitNotFoundException;
import propertyrental.platform.listing.domain.RentalUnitPropertyNotFoundException;
import propertyrental.platform.listing.domain.RentalUnitReferenceNotFoundException;

@WebMvcTest(RentalUnitController.class)
class RentalUnitControllerTest {

    private static final UUID PROPERTY_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID UNIT_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final String PROPERTY_UNITS = "/api/v1/properties/" + PROPERTY_ID + "/rental-units";
    private static final String UNIT = "/api/v1/rental-units/" + UNIT_ID;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RentalUnitService rentalUnitService;

    private static String createBody(String name, String monthlyRent) {

        return """
                {"unitTypeId":1,"name":"%s","description":"Sunny room",
                 "monthlyRent":%s,"availableFrom":"2027-01-01"}
                """.formatted(name, monthlyRent);
    }

    private static String updateBody(String name) {

        return """
                {"unitTypeId":1,"availabilityStatusId":2,"name":"%s","description":"Quiet room",
                 "monthlyRent":2600.00,"availableFrom":"2027-01-01","isFurnished":true}
                """.formatted(name);
    }

    private RentalUnitResponse response() {

        return new RentalUnitResponse(UNIT_ID, PROPERTY_ID, 1L, 1L, "Room 1", "Sunny room",
                new BigDecimal("2500.00"), LocalDate.of(2027, 1, 1), false, Instant.now(), Instant.now());
    }

    // ---- create ----
    @Test
    void createReturns201WithTheCreatedUnit() throws Exception {
        when(rentalUnitService.createRentalUnit(eq(PROPERTY_ID), any(CreateRentalUnitRequest.class)))
                .thenReturn(response());

        mockMvc.perform(post(PROPERTY_UNITS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Room 1", "2500.00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(UNIT_ID.toString()))
                .andExpect(jsonPath("$.propertyId").value(PROPERTY_ID.toString()))
                .andExpect(jsonPath("$.isFurnished").value(false));
    }

    @Test
    void createReturns400WhenNameIsBlank() throws Exception {
        mockMvc.perform(post(PROPERTY_UNITS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("", "2500.00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());

        verifyNoInteractions(rentalUnitService);
    }

    @Test
    void createReturns400WhenMonthlyRentIsZero() throws Exception {
        mockMvc.perform(post(PROPERTY_UNITS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Room 1", "0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.monthlyRent").exists());

        verifyNoInteractions(rentalUnitService);
    }

    @Test
    void createReturns400WhenMonthlyRentIsMissing() throws Exception {
        String noRent = "{\"unitTypeId\":1,\"name\":\"Room 1\",\"description\":\"Sunny room\"}";

        mockMvc.perform(post(PROPERTY_UNITS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(noRent))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.monthlyRent").exists());

        verifyNoInteractions(rentalUnitService);
    }

    @Test
    void createReturns404WhenThePropertyDoesNotExist() throws Exception {
        when(rentalUnitService.createRentalUnit(eq(PROPERTY_ID), any(CreateRentalUnitRequest.class)))
                .thenThrow(new RentalUnitPropertyNotFoundException(PROPERTY_ID));

        mockMvc.perform(post(PROPERTY_UNITS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Room 1", "2500.00")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Property not found"));
    }

    @Test
    void createReturns400WhenAReferencedRecordDoesNotExist() throws Exception {
        when(rentalUnitService.createRentalUnit(eq(PROPERTY_ID), any(CreateRentalUnitRequest.class)))
                .thenThrow(new RentalUnitReferenceNotFoundException("unitTypeId", 99999L));

        mockMvc.perform(post(PROPERTY_UNITS)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Room 1", "2500.00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Referenced record does not exist"));
    }

    // ---- list for a property ----
    @Test
    void listReturns200() throws Exception {
        when(rentalUnitService.getRentalUnits(PROPERTY_ID, null, null)).thenReturn(List.of(response()));

        mockMvc.perform(get(PROPERTY_UNITS))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Room 1"));
    }

    @Test
    void listPassesTheFilters() throws Exception {
        when(rentalUnitService.getRentalUnits(PROPERTY_ID, 1L, true)).thenReturn(List.of());

        mockMvc.perform(get(PROPERTY_UNITS).param("availabilityStatusId", "1").param("isFurnished", "true"))
                .andExpect(status().isOk());

        verify(rentalUnitService).getRentalUnits(PROPERTY_ID, 1L, true);
    }

    @Test
    void listReturns404WhenThePropertyDoesNotExist() throws Exception {
        when(rentalUnitService.getRentalUnits(PROPERTY_ID, null, null))
                .thenThrow(new RentalUnitPropertyNotFoundException(PROPERTY_ID));

        mockMvc.perform(get(PROPERTY_UNITS))
                .andExpect(status().isNotFound());
    }

    @Test
    void listReturns400WhenThePropertyIdIsNotAUuid() throws Exception {
        mockMvc.perform(get("/api/v1/properties/abc/rental-units"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(rentalUnitService);
    }

    // ---- get by id ----
    @Test
    void getByIdReturns200() throws Exception {
        when(rentalUnitService.getRentalUnitById(UNIT_ID)).thenReturn(response());

        mockMvc.perform(get(UNIT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(UNIT_ID.toString()));
    }

    @Test
    void getByIdReturns404WhenNotFound() throws Exception {
        when(rentalUnitService.getRentalUnitById(UNIT_ID)).thenThrow(new RentalUnitNotFoundException(UNIT_ID));

        mockMvc.perform(get(UNIT))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Rental unit not found"));
    }

    @Test
    void getByIdReturns400WhenTheIdIsNotAUuid() throws Exception {
        mockMvc.perform(get("/api/v1/rental-units/abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(rentalUnitService);
    }

    // ---- update ----
    @Test
    void updateReturns200WithTheUpdatedUnit() throws Exception {
        when(rentalUnitService.updateRentalUnit(eq(UNIT_ID), any(UpdateRentalUnitRequest.class)))
                .thenReturn(response());

        mockMvc.perform(put(UNIT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody("Room 1b")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(UNIT_ID.toString()));
    }

    @Test
    void updateReturns400WhenTheBodyIsInvalid() throws Exception {
        mockMvc.perform(put(UNIT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody("")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());

        verifyNoInteractions(rentalUnitService);
    }

    @Test
    void updateReturns404WhenNotFound() throws Exception {
        when(rentalUnitService.updateRentalUnit(eq(UNIT_ID), any(UpdateRentalUnitRequest.class)))
                .thenThrow(new RentalUnitNotFoundException(UNIT_ID));

        mockMvc.perform(put(UNIT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody("Room 1b")))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateReturns400WhenAReferencedRecordDoesNotExist() throws Exception {
        when(rentalUnitService.updateRentalUnit(eq(UNIT_ID), any(UpdateRentalUnitRequest.class)))
                .thenThrow(new RentalUnitReferenceNotFoundException("availabilityStatusId", 99999L));

        mockMvc.perform(put(UNIT)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody("Room 1b")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Referenced record does not exist"));
    }

    // ---- delete ----
    @Test
    void deleteReturns204WithNoBody() throws Exception {
        mockMvc.perform(delete(UNIT))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    @Test
    void deleteReturns404WhenNotFound() throws Exception {
        doThrow(new RentalUnitNotFoundException(UNIT_ID)).when(rentalUnitService).deleteRentalUnit(UNIT_ID);

        mockMvc.perform(delete(UNIT))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteReturns409WhenTheUnitIsInUse() throws Exception {
        doThrow(new RentalUnitInUseException(UNIT_ID)).when(rentalUnitService).deleteRentalUnit(UNIT_ID);

        mockMvc.perform(delete(UNIT))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Rental unit in use"));
    }
}