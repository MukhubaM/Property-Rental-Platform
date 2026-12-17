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

import propertyrental.platform.listing.api.controller.PropertyFacilityController;
import propertyrental.platform.listing.api.dto.request.SetPropertyFacilitiesRequest;
import propertyrental.platform.listing.api.dto.response.FacilityResponse;
import propertyrental.platform.listing.application.service.PropertyFacilityService;
import propertyrental.platform.listing.domain.FacilityNotFoundException;
import propertyrental.platform.listing.domain.PropertyFacilityAlreadyExistsException;
import propertyrental.platform.listing.domain.PropertyFacilityDuplicateIdsException;
import propertyrental.platform.listing.domain.PropertyFacilityNotAttachedException;
import propertyrental.platform.listing.domain.PropertyFacilityPropertyNotFoundException;

@WebMvcTest(PropertyFacilityController.class)
class PropertyFacilityControllerTest {

    private static final UUID PROPERTY_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final String BASE = "/api/v1/properties/" + PROPERTY_ID + "/facilities";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PropertyFacilityService propertyFacilityService;

    // ---- list ----
    @Test
    void getReturns200WithTheFacilities() throws Exception {
        when(propertyFacilityService.getFacilities(PROPERTY_ID))
                .thenReturn(List.of(new FacilityResponse(1L, "CCTV", "CCTV")));

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].code").value("CCTV"));
    }

    @Test
    void getReturns404WhenPropertyDoesNotExist() throws Exception {
        when(propertyFacilityService.getFacilities(PROPERTY_ID))
                .thenThrow(new PropertyFacilityPropertyNotFoundException(PROPERTY_ID));

        mockMvc.perform(get(BASE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Property not found"));
    }

    @Test
    void getReturns400WhenPropertyIdIsNotAUuid() throws Exception {
        mockMvc.perform(get("/api/v1/properties/abc/facilities"))
                .andExpect(status().isBadRequest());
    }

    // ---- replace ----
    @Test
    void putReturns200WithTheNewSet() throws Exception {
        when(propertyFacilityService.replaceFacilities(eq(PROPERTY_ID), any(SetPropertyFacilitiesRequest.class)))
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

        verifyNoInteractions(propertyFacilityService);
    }

    @Test
    void putReturns400WhenIdsAreDuplicated() throws Exception {
        when(propertyFacilityService.replaceFacilities(eq(PROPERTY_ID), any(SetPropertyFacilitiesRequest.class)))
                .thenThrow(new PropertyFacilityDuplicateIdsException());

        mockMvc.perform(put(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"facilityIds\":[2,2]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Duplicate facility ids"));
    }

    @Test
    void putReturns404WhenAFacilityDoesNotExist() throws Exception {
        when(propertyFacilityService.replaceFacilities(eq(PROPERTY_ID), any(SetPropertyFacilitiesRequest.class)))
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
        when(propertyFacilityService.addFacility(PROPERTY_ID, 1L))
                .thenReturn(new FacilityResponse(1L, "CCTV", "CCTV"));

        mockMvc.perform(post(BASE + "/1"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("CCTV"));
    }

    @Test
    void postReturns409WhenAlreadyAttached() throws Exception {
        when(propertyFacilityService.addFacility(PROPERTY_ID, 1L))
                .thenThrow(new PropertyFacilityAlreadyExistsException(1L));

        mockMvc.perform(post(BASE + "/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Facility already attached"));
    }

    @Test
    void postReturns404WhenTheFacilityDoesNotExist() throws Exception {
        when(propertyFacilityService.addFacility(PROPERTY_ID, 99999L))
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
        doThrow(new PropertyFacilityNotAttachedException(1L))
                .when(propertyFacilityService).removeFacility(PROPERTY_ID, 1L);

        mockMvc.perform(delete(BASE + "/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Facility not attached"));
    }
}
