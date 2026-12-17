package propertyrental.platform.listing.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import propertyrental.platform.listing.api.controller.UnitFacilityController;
import propertyrental.platform.listing.api.dto.request.SetUnitFacilitiesRequest;
import propertyrental.platform.listing.api.dto.response.FacilityResponse;
import propertyrental.platform.listing.application.service.UnitFacilityService;
import propertyrental.platform.listing.domain.FacilityNotFoundException;
import propertyrental.platform.listing.domain.UnitFacilityAlreadyExistsException;
import propertyrental.platform.listing.domain.UnitFacilityDuplicateIdsException;
import propertyrental.platform.listing.domain.UnitFacilityNotAttachedException;
import propertyrental.platform.listing.domain.UnitFacilityRentalUnitNotFoundException;

@WebMvcTest(UnitFacilityController.class)
class UnitFacilityControllerTest {

    private static final UUID UNIT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final String BASE = "/api/v1/rental-units/" + UNIT_ID + "/facilities";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UnitFacilityService unitFacilityService;

    // ---- list ----
    @Test
    void getReturns200WithTheFacilities() throws Exception {
        when(unitFacilityService.getFacilities(UNIT_ID))
                .thenReturn(List.of(new FacilityResponse(1L, "CCTV", "CCTV")));

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].code").value("CCTV"));
    }

    @Test
    void getReturns404WhenRentalUnitDoesNotExist() throws Exception {
        when(unitFacilityService.getFacilities(UNIT_ID))
                .thenThrow(new UnitFacilityRentalUnitNotFoundException(UNIT_ID));

        mockMvc.perform(get(BASE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Rental unit not found"));
    }

    @Test
    void getReturns400WhenRentalUnitIdIsNotAUuid() throws Exception {
        mockMvc.perform(get("/api/v1/rental-units/abc/facilities"))
                .andExpect(status().isBadRequest());
    }

    // ---- replace ----
    @Test
    void putReturns200WithTheNewSet() throws Exception {
        when(unitFacilityService.replaceFacilities(eq(UNIT_ID), any(SetUnitFacilitiesRequest.class)))
                .thenReturn(List.of(new FacilityResponse(2L, "WIFI", "Wi-Fi")));

        mockMvc.perform(put(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"facilityIds\":[2]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("WIFI"));
    }

    @Test
    void putReturns400WhenFacilityIdsIsMissing() throws Exception {
        mockMvc.perform(put(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.facilityIds").exists());

        verifyNoInteractions(unitFacilityService);
    }

    @Test
    void putReturns400WhenIdsAreDuplicated() throws Exception {
        when(unitFacilityService.replaceFacilities(eq(UNIT_ID), any(SetUnitFacilitiesRequest.class)))
                .thenThrow(new UnitFacilityDuplicateIdsException());

        mockMvc.perform(put(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"facilityIds\":[2,2]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Duplicate facility ids"));
    }

    @Test
    void putReturns404WhenAFacilityDoesNotExist() throws Exception {
        when(unitFacilityService.replaceFacilities(eq(UNIT_ID), any(SetUnitFacilitiesRequest.class)))
                .thenThrow(new FacilityNotFoundException(99999L));

        mockMvc.perform(put(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"facilityIds\":[99999]}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Facility not found"));
    }

    // ---- add ----
    @Test
    void postReturns201WithTheAttachedFacility() throws Exception {
        when(unitFacilityService.addFacility(UNIT_ID, 1L))
                .thenReturn(new FacilityResponse(1L, "CCTV", "CCTV"));

        mockMvc.perform(post(BASE + "/1"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("CCTV"));
    }

    @Test
    void postReturns409WhenAlreadyAttached() throws Exception {
        when(unitFacilityService.addFacility(UNIT_ID, 1L))
                .thenThrow(new UnitFacilityAlreadyExistsException(1L));

        mockMvc.perform(post(BASE + "/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Facility already attached"));
    }

    @Test
    void postReturns404WhenTheFacilityDoesNotExist() throws Exception {
        when(unitFacilityService.addFacility(UNIT_ID, 99999L))
                .thenThrow(new FacilityNotFoundException(99999L));

        mockMvc.perform(post(BASE + "/99999"))
                .andExpect(status().isNotFound());
    }

    // ---- remove ----
    @Test
    void deleteReturns204WithNoBody() throws Exception {
        mockMvc.perform(delete(BASE + "/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    @Test
    void deleteReturns404WhenNotAttached() throws Exception {
        doThrow(new UnitFacilityNotAttachedException(1L))
                .when(unitFacilityService).removeFacility(UNIT_ID, 1L);

        mockMvc.perform(delete(BASE + "/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Facility not attached"));
    }
}
