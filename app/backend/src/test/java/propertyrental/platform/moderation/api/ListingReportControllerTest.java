package propertyrental.platform.moderation.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

import java.time.Instant;
import java.util.UUID;
import java.util.List;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import propertyrental.platform.moderation.api.controller.ListingReportController;
import propertyrental.platform.moderation.api.dto.request.CreateListingReportRequest;
import propertyrental.platform.moderation.api.dto.response.ListingReportResponse;
import propertyrental.platform.moderation.application.service.ListingReportService;
import propertyrental.platform.moderation.domain.InvalidReportTargetException;
import propertyrental.platform.moderation.domain.ReportPropertyNotFoundException;
import propertyrental.platform.moderation.domain.ReportReasonNotFoundException;
import propertyrental.platform.moderation.domain.ReportRentalUnitNotFoundException;
import propertyrental.platform.moderation.domain.ReportReporterInactiveException;
import propertyrental.platform.moderation.domain.ReportReporterNotFoundException;
import propertyrental.platform.moderation.domain.ListingReportNotFoundException;
import propertyrental.platform.moderation.domain.InvalidReportPageRequestException;
import propertyrental.platform.shared.PageResponse;
import propertyrental.platform.moderation.api.dto.request.ChangeReportStatusRequest;
import propertyrental.platform.moderation.domain.ListingReportNotFoundException;
import propertyrental.platform.moderation.domain.ReportStatusNotFoundException;

@WebMvcTest(ListingReportController.class)
class ListingReportControllerTest {

    private static final UUID REPORTER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID PROPERTY_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID UNIT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID REPORT_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final String URL = "/api/v1/listing-reports";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ListingReportService listingReportService;

    private static String propertyBody(String description) {

        return """
                {"reporterId":"%s","propertyId":"%s","reasonId":2,"description":"%s"}
                """.formatted(REPORTER_ID, PROPERTY_ID, description);
    }

    private ListingReportResponse response() {

        return new ListingReportResponse(REPORT_ID, REPORTER_ID, PROPERTY_ID, null, 2L, 1L,
                "Looks like a scam", Instant.parse("2026-11-27T08:00:00Z"), Instant.parse("2026-11-27T08:00:00Z"));
    }

    @Test
    void reportReturns201WithTheCreatedReport() throws Exception {
        when(listingReportService.reportListing(any(CreateListingReportRequest.class))).thenReturn(response());

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(propertyBody("Looks like a scam")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(REPORT_ID.toString()))
                .andExpect(jsonPath("$.reporterId").value(REPORTER_ID.toString()))
                .andExpect(jsonPath("$.propertyId").value(PROPERTY_ID.toString()))
                .andExpect(jsonPath("$.rentalUnitId").doesNotExist())
                .andExpect(jsonPath("$.reportStatusId").value(1));
    }

    @Test
    void reportReturns400WhenTheDescriptionIsBlank() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(propertyBody("")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.description").exists());

        verifyNoInteractions(listingReportService);
    }

    @Test
    void reportReturns400WhenTheDescriptionIsTooLong() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(propertyBody("A".repeat(2001))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.description").exists());

        verifyNoInteractions(listingReportService);
    }

    @Test
    void reportReturns400WhenTheReporterIdIsMissing() throws Exception {
        String body = "{\"propertyId\":\"" + PROPERTY_ID + "\",\"reasonId\":2,\"description\":\"x\"}";

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.reporterId").exists());

        verifyNoInteractions(listingReportService);
    }

    @Test
    void reportReturns400WhenTheReasonIdIsMissing() throws Exception {
        String body = "{\"reporterId\":\"" + REPORTER_ID + "\",\"propertyId\":\"" + PROPERTY_ID
                + "\",\"description\":\"x\"}";

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.reasonId").exists());

        verifyNoInteractions(listingReportService);
    }

    @Test
    void reportReturns400WhenTheReporterIdIsNotAUuid() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(propertyBody("x").replace(REPORTER_ID.toString(), "abc")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(listingReportService);
    }

    @Test
    void reportReturns400WhenTheTargetIsInvalid() throws Exception {
        when(listingReportService.reportListing(any(CreateListingReportRequest.class)))
                .thenThrow(new InvalidReportTargetException("Exactly one of propertyId and rentalUnitId must be given"));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(propertyBody("Looks like a scam")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid report target"));
    }

    @Test
    void reportReturns400WhenTheReporterIsNotActive() throws Exception {
        when(listingReportService.reportListing(any(CreateListingReportRequest.class)))
                .thenThrow(new ReportReporterInactiveException(REPORTER_ID));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(propertyBody("Looks like a scam")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Reporter is not active"));
    }

    @Test
    void reportReturns404WhenTheReporterDoesNotExist() throws Exception {
        when(listingReportService.reportListing(any(CreateListingReportRequest.class)))
                .thenThrow(new ReportReporterNotFoundException(REPORTER_ID));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(propertyBody("Looks like a scam")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Reporter not found"));
    }

    @Test
    void reportReturns404WhenThePropertyDoesNotExist() throws Exception {
        when(listingReportService.reportListing(any(CreateListingReportRequest.class)))
                .thenThrow(new ReportPropertyNotFoundException(PROPERTY_ID));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(propertyBody("Looks like a scam")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Property not found"));
    }

    @Test
    void reportReturns404WhenTheRentalUnitDoesNotExist() throws Exception {
        when(listingReportService.reportListing(any(CreateListingReportRequest.class)))
                .thenThrow(new ReportRentalUnitNotFoundException(UNIT_ID));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(propertyBody("Looks like a scam")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Rental unit not found"));
    }

    @Test
    void reportReturns404WhenTheReasonDoesNotExist() throws Exception {
        when(listingReportService.reportListing(any(CreateListingReportRequest.class)))
                .thenThrow(new ReportReasonNotFoundException(2L));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(propertyBody("Looks like a scam")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Report reason not found"));
    }

    // ---- get by id ----
    @Test
    void getByIdReturns200WithTheReport() throws Exception {
        when(listingReportService.getReportById(REPORT_ID)).thenReturn(response());

        mockMvc.perform(get(URL + "/" + REPORT_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(REPORT_ID.toString()))
                .andExpect(jsonPath("$.reporterId").value(REPORTER_ID.toString()))
                .andExpect(jsonPath("$.propertyId").value(PROPERTY_ID.toString()))
                .andExpect(jsonPath("$.description").value("Looks like a scam"))
                .andExpect(jsonPath("$.reportStatusId").value(1));
    }

    @Test
    void getByIdReturns404WhenNotFound() throws Exception {
        when(listingReportService.getReportById(REPORT_ID)).thenThrow(new ListingReportNotFoundException(REPORT_ID));

        mockMvc.perform(get(URL + "/" + REPORT_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Listing report not found"));
    }

    @Test
    void getByIdReturns400WhenTheIdIsNotAUuid() throws Exception {
        mockMvc.perform(get(URL + "/abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(listingReportService);
    }

    // ---- list ----
    @Test
    void listReturns200WithAPageUsingTheDefaults() throws Exception {
        when(listingReportService.getReports(0, 20, null, null, null, null, null))
                .thenReturn(new PageResponse<>(List.of(response()), 0, 20, 1L, 1));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(REPORT_ID.toString()))
                .andExpect(jsonPath("$.content[0].description").value("Looks like a scam"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void listPassesEveryParameterToTheService() throws Exception {
        when(listingReportService.getReports(1, 5, 1L, 2L, PROPERTY_ID, UNIT_ID, REPORTER_ID))
                .thenReturn(new PageResponse<>(List.of(), 1, 5, 0L, 0));

        mockMvc.perform(get(URL)
                        .param("page", "1")
                        .param("size", "5")
                        .param("reportStatusId", "1")
                        .param("reasonId", "2")
                        .param("propertyId", PROPERTY_ID.toString())
                        .param("rentalUnitId", UNIT_ID.toString())
                        .param("reporterId", REPORTER_ID.toString()))
                .andExpect(status().isOk());

        verify(listingReportService).getReports(1, 5, 1L, 2L, PROPERTY_ID, UNIT_ID, REPORTER_ID);
    }

    @Test
    void listReturns400WhenThePagingIsInvalid() throws Exception {
        when(listingReportService.getReports(0, 101, null, null, null, null, null))
                .thenThrow(new InvalidReportPageRequestException("size must be between 1 and 100"));

        mockMvc.perform(get(URL).param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid paging parameters"));
    }

    @Test
    void listReturns400WhenAFilterIdIsNotANumber() throws Exception {
        mockMvc.perform(get(URL).param("reasonId", "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(listingReportService);
    }

    @Test
    void listReturns400WhenAUuidFilterIsNotAUuid() throws Exception {
        mockMvc.perform(get(URL).param("propertyId", "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(listingReportService);
    }

    @Test
    void listReturns400WhenThePageIsNotANumber() throws Exception {
        mockMvc.perform(get(URL).param("page", "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(listingReportService);
    }

    // ---- change status ----
    private static final String STATUS_URL = URL + "/" + REPORT_ID + "/status";

    @Test
    void changeStatusReturns200WithTheUpdatedReport() throws Exception {
        when(listingReportService.changeStatus(eq(REPORT_ID), any(ChangeReportStatusRequest.class)))
                .thenReturn(new ListingReportResponse(REPORT_ID, REPORTER_ID, PROPERTY_ID, null, 2L, 3L,
                        "Looks like a scam", Instant.parse("2026-11-27T08:00:00Z"), Instant.parse("2026-11-27T09:00:00Z")));

        mockMvc.perform(patch(STATUS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reportStatusId\":3}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(REPORT_ID.toString()))
                .andExpect(jsonPath("$.reportStatusId").value(3));
    }

    @Test
    void changeStatusReturns400WhenTheStatusIdIsMissing() throws Exception {
        mockMvc.perform(patch(STATUS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.reportStatusId").exists());

        verifyNoInteractions(listingReportService);
    }

    @Test
    void changeStatusReturns400WhenTheStatusIdIsNotANumber() throws Exception {
        mockMvc.perform(patch(STATUS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reportStatusId\":\"abc\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(listingReportService);
    }

    @Test
    void changeStatusReturns400WhenTheReportIdIsNotAUuid() throws Exception {
        mockMvc.perform(patch(URL + "/abc/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reportStatusId\":3}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(listingReportService);
    }

    @Test
    void changeStatusReturns404WhenTheReportDoesNotExist() throws Exception {
        when(listingReportService.changeStatus(eq(REPORT_ID), any(ChangeReportStatusRequest.class)))
                .thenThrow(new ListingReportNotFoundException(REPORT_ID));

        mockMvc.perform(patch(STATUS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reportStatusId\":3}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Listing report not found"));
    }

    @Test
    void changeStatusReturns404WhenTheStatusDoesNotExist() throws Exception {
        when(listingReportService.changeStatus(eq(REPORT_ID), any(ChangeReportStatusRequest.class)))
                .thenThrow(new ReportStatusNotFoundException(99999L));

        mockMvc.perform(patch(STATUS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reportStatusId\":99999}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Report status not found"));
    }
}