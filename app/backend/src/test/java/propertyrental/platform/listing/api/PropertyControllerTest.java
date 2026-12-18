package propertyrental.platform.listing.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.doThrow;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import java.util.List;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import propertyrental.platform.listing.api.controller.PropertyController;
import propertyrental.platform.listing.api.dto.request.CreatePropertyRequest;
import propertyrental.platform.listing.api.dto.response.PropertyResponse;
import propertyrental.platform.listing.application.service.PropertyService;
import propertyrental.platform.listing.domain.PropertyLocationMismatchException;
import propertyrental.platform.listing.domain.PropertyReferenceNotFoundException;
import propertyrental.platform.listing.domain.PropertyNotFoundException;
import propertyrental.platform.listing.domain.InvalidPropertyPageRequestException;
import propertyrental.platform.shared.PageResponse;
import propertyrental.platform.listing.api.dto.request.UpdatePropertyRequest;
import propertyrental.platform.listing.domain.PropertyInUseException;

@WebMvcTest(PropertyController.class)
class PropertyControllerTest {

    private static final UUID OWNER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID PROPERTY_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PropertyService propertyService;

    private static String body(String title, String latitude) {

        return """
                {"ownerId":"%s","propertyTypeId":1,"provinceId":3,"cityId":5,"suburbId":7,
                 "title":"%s","description":"Two rooms near the taxi rank",
                 "streetAddress":"12 Church Street","postalCode":"0699",
                 "latitude":%s,"longitude":29.4689}
                """.formatted(OWNER_ID, title, latitude);
    }

    private PropertyResponse response() {

        return new PropertyResponse(PROPERTY_ID, OWNER_ID, 1L, 1L, 3L, 5L, 7L, "Sunny flat",
                "Two rooms near the taxi rank", "12 Church Street", "0699",
                new BigDecimal("-23.9045"), new BigDecimal("29.4689"), Instant.now(), Instant.now());
    }

    @Test
    void createReturns201WithCreatedProperty() throws Exception {
        when(propertyService.createProperty(any(CreatePropertyRequest.class))).thenReturn(response());

        mockMvc.perform(post("/api/v1/properties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Sunny flat", "-23.9045")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(PROPERTY_ID.toString()))
                .andExpect(jsonPath("$.ownerId").value(OWNER_ID.toString()))
                .andExpect(jsonPath("$.listingStatusId").value(1))
                .andExpect(jsonPath("$.title").value("Sunny flat"));
    }

    @Test
    void createReturns400WhenTitleIsBlank() throws Exception {
        mockMvc.perform(post("/api/v1/properties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("", "-23.9045")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists());

        verifyNoInteractions(propertyService);
    }

    @Test
    void createReturns400WhenLatitudeIsOutOfRange() throws Exception {
        mockMvc.perform(post("/api/v1/properties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Sunny flat", "91.0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.latitude").exists());

        verifyNoInteractions(propertyService);
    }

    @Test
    void createReturns400WhenOwnerIdIsMissing() throws Exception {
        String noOwner = "{\"propertyTypeId\":1,\"provinceId\":3,\"cityId\":5,\"title\":\"Sunny flat\","
                + "\"description\":\"Two rooms\",\"streetAddress\":\"12 Church Street\",\"postalCode\":\"0699\","
                + "\"latitude\":-23.9,\"longitude\":29.4}";

        mockMvc.perform(post("/api/v1/properties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(noOwner))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.ownerId").exists());

        verifyNoInteractions(propertyService);
    }

    @Test
    void createReturns400WhenOwnerIdIsNotAUuid() throws Exception {
        String badOwner = body("Sunny flat", "-23.9045").replace(OWNER_ID.toString(), "abc");

        mockMvc.perform(post("/api/v1/properties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(badOwner))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(propertyService);
    }

    @Test
    void createReturns400WhenAReferencedRecordDoesNotExist() throws Exception {
        when(propertyService.createProperty(any(CreatePropertyRequest.class)))
                .thenThrow(new PropertyReferenceNotFoundException("ownerId", OWNER_ID));

        mockMvc.perform(post("/api/v1/properties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Sunny flat", "-23.9045")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Referenced record does not exist"));
    }

    @Test
    void createReturns400WhenTheLocationIsInconsistent() throws Exception {
        when(propertyService.createProperty(any(CreatePropertyRequest.class)))
                .thenThrow(new PropertyLocationMismatchException("City 5 does not belong to province 3"));

        mockMvc.perform(post("/api/v1/properties")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Sunny flat", "-23.9045")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Inconsistent location"));
    }

    // ---- get by id ----
    @Test
    void getByIdReturns200WithTheProperty() throws Exception {
        when(propertyService.getPropertyById(PROPERTY_ID)).thenReturn(response());

        mockMvc.perform(get("/api/v1/properties/" + PROPERTY_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(PROPERTY_ID.toString()))
                .andExpect(jsonPath("$.ownerId").value(OWNER_ID.toString()))
                .andExpect(jsonPath("$.title").value("Sunny flat"));
    }

    @Test
    void getByIdReturns404WhenNotFound() throws Exception {
        when(propertyService.getPropertyById(PROPERTY_ID)).thenThrow(new PropertyNotFoundException(PROPERTY_ID));

        mockMvc.perform(get("/api/v1/properties/" + PROPERTY_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Property not found"));
    }

    @Test
    void getByIdReturns400WhenTheIdIsNotAUuid() throws Exception {
        mockMvc.perform(get("/api/v1/properties/abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(propertyService);
    }

    // ---- list ----
    @Test
    void listReturns200WithAPageUsingTheDefaults() throws Exception {
        when(propertyService.getProperties(0, 20, null, null, null, null, null, null))
                .thenReturn(new PageResponse<>(List.of(response()), 0, 20, 1L, 1));

        mockMvc.perform(get("/api/v1/properties"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(PROPERTY_ID.toString()))
                .andExpect(jsonPath("$.content[0].title").value("Sunny flat"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void listPassesEveryParameterToTheService() throws Exception {
        when(propertyService.getProperties(1, 5, 3L, 5L, 7L, 1L, 2L, OWNER_ID))
                .thenReturn(new PageResponse<>(List.of(), 1, 5, 0L, 0));

        mockMvc.perform(get("/api/v1/properties")
                        .param("page", "1")
                        .param("size", "5")
                        .param("provinceId", "3")
                        .param("cityId", "5")
                        .param("suburbId", "7")
                        .param("propertyTypeId", "1")
                        .param("listingStatusId", "2")
                        .param("ownerId", OWNER_ID.toString()))
                .andExpect(status().isOk());

        verify(propertyService).getProperties(1, 5, 3L, 5L, 7L, 1L, 2L, OWNER_ID);
    }

    @Test
    void listReturns400WhenThePagingIsInvalid() throws Exception {
        when(propertyService.getProperties(0, 101, null, null, null, null, null, null))
                .thenThrow(new InvalidPropertyPageRequestException("size must be between 1 and 100"));

        mockMvc.perform(get("/api/v1/properties").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid paging parameters"));
    }

    @Test
    void listReturns400WhenAFilterIdIsNotANumber() throws Exception {
        mockMvc.perform(get("/api/v1/properties").param("provinceId", "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(propertyService);
    }

    @Test
    void listReturns400WhenTheOwnerIdIsNotAUuid() throws Exception {
        mockMvc.perform(get("/api/v1/properties").param("ownerId", "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(propertyService);
    }

    @Test
    void listReturns400WhenThePageIsNotANumber() throws Exception {
        mockMvc.perform(get("/api/v1/properties").param("page", "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(propertyService);
    }

    // ---- update ----
    private static String updateBody(String title, String latitude) {
        return """
            {"propertyTypeId":1,"listingStatusId":2,"provinceId":3,"cityId":5,"suburbId":7,
             "title":"%s","description":"Three rooms near the taxi rank",
             "streetAddress":"14 Church Street","postalCode":"0700",
             "latitude":%s,"longitude":29.4}
            """.formatted(title, latitude);
    }

    private PropertyResponse updatedResponse() {
        return new PropertyResponse(PROPERTY_ID, OWNER_ID, 1L, 2L, 3L, 5L, 7L, "Sunny flat 2",
                "Three rooms near the taxi rank", "14 Church Street", "0700",
                new BigDecimal("-23.9"), new BigDecimal("29.4"), Instant.now(), Instant.now());
    }

    @Test
    void updateReturns200WithTheUpdatedProperty() throws Exception {
        when(propertyService.updateProperty(eq(PROPERTY_ID), any(UpdatePropertyRequest.class)))
                .thenReturn(updatedResponse());

        mockMvc.perform(put("/api/v1/properties/" + PROPERTY_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody("Sunny flat 2", "-23.9")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(PROPERTY_ID.toString()))
                .andExpect(jsonPath("$.ownerId").value(OWNER_ID.toString()))
                .andExpect(jsonPath("$.listingStatusId").value(2))
                .andExpect(jsonPath("$.title").value("Sunny flat 2"));
    }

    @Test
    void updateReturns400WhenTheTitleIsBlank() throws Exception {
        mockMvc.perform(put("/api/v1/properties/" + PROPERTY_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody("", "-23.9")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists());

        verifyNoInteractions(propertyService);
    }

    @Test
    void updateReturns400WhenTheLatitudeIsOutOfRange() throws Exception {
        mockMvc.perform(put("/api/v1/properties/" + PROPERTY_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody("Sunny flat 2", "91.0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.latitude").exists());

        verifyNoInteractions(propertyService);
    }

    @Test
    void updateReturns400WhenTheListingStatusIdIsMissing() throws Exception {
        String noStatus = updateBody("Sunny flat 2", "-23.9").replace("\"listingStatusId\":2,", "");

        mockMvc.perform(put("/api/v1/properties/" + PROPERTY_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(noStatus))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.listingStatusId").exists());

        verifyNoInteractions(propertyService);
    }

    @Test
    void updateReturns400WhenTheIdIsNotAUuid() throws Exception {
        mockMvc.perform(put("/api/v1/properties/abc")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody("Sunny flat 2", "-23.9")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(propertyService);
    }

    @Test
    void updateReturns404WhenThePropertyDoesNotExist() throws Exception {
        when(propertyService.updateProperty(eq(PROPERTY_ID), any(UpdatePropertyRequest.class)))
                .thenThrow(new PropertyNotFoundException(PROPERTY_ID));

        mockMvc.perform(put("/api/v1/properties/" + PROPERTY_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody("Sunny flat 2", "-23.9")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Property not found"));
    }

    @Test
    void updateReturns400WhenAReferencedRecordDoesNotExist() throws Exception {
        when(propertyService.updateProperty(eq(PROPERTY_ID), any(UpdatePropertyRequest.class)))
                .thenThrow(new PropertyReferenceNotFoundException("propertyTypeId", 99999L));

        mockMvc.perform(put("/api/v1/properties/" + PROPERTY_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody("Sunny flat 2", "-23.9")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Referenced record does not exist"));
    }

    @Test
    void updateReturns400WhenTheLocationIsInconsistent() throws Exception {
        when(propertyService.updateProperty(eq(PROPERTY_ID), any(UpdatePropertyRequest.class)))
                .thenThrow(new PropertyLocationMismatchException("City 5 does not belong to province 3"));

        mockMvc.perform(put("/api/v1/properties/" + PROPERTY_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody("Sunny flat 2", "-23.9")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Inconsistent location"));
    }

    // ---- delete ----
    @Test
    void deleteReturns204WithNoBody() throws Exception {
        mockMvc.perform(delete("/api/v1/properties/" + PROPERTY_ID))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    @Test
    void deleteReturns404WhenThePropertyDoesNotExist() throws Exception {
        doThrow(new PropertyNotFoundException(PROPERTY_ID)).when(propertyService).deleteProperty(PROPERTY_ID);

        mockMvc.perform(delete("/api/v1/properties/" + PROPERTY_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Property not found"));
    }

    @Test
    void deleteReturns409WhenThePropertyIsInUse() throws Exception {
        doThrow(new PropertyInUseException(PROPERTY_ID)).when(propertyService).deleteProperty(PROPERTY_ID);

        mockMvc.perform(delete("/api/v1/properties/" + PROPERTY_ID))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Property in use"));
    }

    @Test
    void deleteReturns400WhenTheIdIsNotAUuid() throws Exception {
        mockMvc.perform(delete("/api/v1/properties/abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(propertyService);
    }
}