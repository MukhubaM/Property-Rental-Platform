package propertyrental.platform.inquiry.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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

import propertyrental.platform.inquiry.api.controller.InquiryController;
import propertyrental.platform.inquiry.api.dto.request.CreateInquiryRequest;
import propertyrental.platform.inquiry.api.dto.response.InquiryResponse;
import propertyrental.platform.inquiry.application.service.InquiryService;
import propertyrental.platform.inquiry.domain.InquiryRentalUnitNotFoundException;
import propertyrental.platform.inquiry.domain.InquirySenderInactiveException;
import propertyrental.platform.inquiry.domain.InquirySenderNotFoundException;
import propertyrental.platform.inquiry.domain.InquiryNotFoundException;
import propertyrental.platform.inquiry.domain.InvalidInquiryPageRequestException;
import propertyrental.platform.shared.PageResponse;
import propertyrental.platform.inquiry.api.dto.request.ChangeInquiryStatusRequest;
import propertyrental.platform.inquiry.domain.InquiryStatusNotFoundException;

@WebMvcTest(InquiryController.class)
class InquiryControllerTest {

    private static final UUID UNIT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID SENDER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID INQUIRY_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final String URL = "/api/v1/rental-units/" + UNIT_ID + "/inquiries";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InquiryService inquiryService;

    private static String body(String senderId, String message) {

        return "{\"senderId\":\"" + senderId + "\",\"message\":\"" + message + "\"}";
    }

    private InquiryResponse response() {

        return new InquiryResponse(INQUIRY_ID, UNIT_ID, SENDER_ID, 1L, "Is the room still available?",
                Instant.parse("2026-11-27T08:00:00Z"), Instant.parse("2026-11-27T08:00:00Z"));
    }

    @Test
    void sendReturns201WithTheCreatedInquiry() throws Exception {
        when(inquiryService.sendInquiry(eq(UNIT_ID), any(CreateInquiryRequest.class))).thenReturn(response());

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(SENDER_ID.toString(), "Is the room still available?")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(INQUIRY_ID.toString()))
                .andExpect(jsonPath("$.rentalUnitId").value(UNIT_ID.toString()))
                .andExpect(jsonPath("$.senderId").value(SENDER_ID.toString()))
                .andExpect(jsonPath("$.inquiryStatusId").value(1))
                .andExpect(jsonPath("$.message").value("Is the room still available?"));
    }

    @Test
    void sendReturns400WhenTheMessageIsBlank() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(SENDER_ID.toString(), "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.message").exists());

        verifyNoInteractions(inquiryService);
    }

    @Test
    void sendReturns400WhenTheMessageIsTooLong() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(SENDER_ID.toString(), "A".repeat(2001))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.message").exists());

        verifyNoInteractions(inquiryService);
    }

    @Test
    void sendReturns400WhenTheSenderIdIsMissing() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"message\":\"Hello\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.senderId").exists());

        verifyNoInteractions(inquiryService);
    }

    @Test
    void sendReturns400WhenTheSenderIdIsNotAUuid() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("abc", "Hello")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(inquiryService);
    }

    @Test
    void sendReturns400WhenTheRentalUnitIdIsNotAUuid() throws Exception {
        mockMvc.perform(post("/api/v1/rental-units/abc/inquiries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(SENDER_ID.toString(), "Hello")))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(inquiryService);
    }

    @Test
    void sendReturns404WhenTheRentalUnitDoesNotExist() throws Exception {
        when(inquiryService.sendInquiry(eq(UNIT_ID), any(CreateInquiryRequest.class)))
                .thenThrow(new InquiryRentalUnitNotFoundException(UNIT_ID));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(SENDER_ID.toString(), "Hello")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Rental unit not found"));
    }

    @Test
    void sendReturns404WhenTheSenderDoesNotExist() throws Exception {
        when(inquiryService.sendInquiry(eq(UNIT_ID), any(CreateInquiryRequest.class)))
                .thenThrow(new InquirySenderNotFoundException(SENDER_ID));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(SENDER_ID.toString(), "Hello")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Sender not found"));
    }

    @Test
    void sendReturns400WhenTheSenderIsNotActive() throws Exception {
        when(inquiryService.sendInquiry(eq(UNIT_ID), any(CreateInquiryRequest.class)))
                .thenThrow(new InquirySenderInactiveException(SENDER_ID));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body(SENDER_ID.toString(), "Hello")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Sender is not active"));
    }

    // ---- get by id ----
    @Test
    void getByIdReturns200WithTheInquiry() throws Exception {
        when(inquiryService.getInquiryById(INQUIRY_ID)).thenReturn(response());

        mockMvc.perform(get("/api/v1/inquiries/" + INQUIRY_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(INQUIRY_ID.toString()))
                .andExpect(jsonPath("$.message").value("Is the room still available?"))
                .andExpect(jsonPath("$.inquiryStatusId").value(1));
    }

    @Test
    void getByIdReturns404WhenNotFound() throws Exception {
        when(inquiryService.getInquiryById(INQUIRY_ID)).thenThrow(new InquiryNotFoundException(INQUIRY_ID));

        mockMvc.perform(get("/api/v1/inquiries/" + INQUIRY_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Inquiry not found"));
    }

    @Test
    void getByIdReturns400WhenTheIdIsNotAUuid() throws Exception {
        mockMvc.perform(get("/api/v1/inquiries/abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(inquiryService);
    }

    // ---- list for a rental unit ----
    @Test
    void listForRentalUnitReturns200WithAPageUsingTheDefaults() throws Exception {
        when(inquiryService.getInquiriesForRentalUnit(UNIT_ID, 0, 20))
                .thenReturn(new PageResponse<>(List.of(response()), 0, 20, 1L, 1));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(INQUIRY_ID.toString()))
                .andExpect(jsonPath("$.content[0].message").value("Is the room still available?"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void listForRentalUnitPassesThePagingParameters() throws Exception {
        when(inquiryService.getInquiriesForRentalUnit(UNIT_ID, 1, 5))
                .thenReturn(new PageResponse<>(List.of(), 1, 5, 0L, 0));

        mockMvc.perform(get(URL).param("page", "1").param("size", "5"))
                .andExpect(status().isOk());

        verify(inquiryService).getInquiriesForRentalUnit(UNIT_ID, 1, 5);
    }

    @Test
    void listForRentalUnitReturns404WhenTheUnitDoesNotExist() throws Exception {
        when(inquiryService.getInquiriesForRentalUnit(UNIT_ID, 0, 20))
                .thenThrow(new InquiryRentalUnitNotFoundException(UNIT_ID));

        mockMvc.perform(get(URL))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Rental unit not found"));
    }

    @Test
    void listForRentalUnitReturns400WhenThePagingIsInvalid() throws Exception {
        when(inquiryService.getInquiriesForRentalUnit(UNIT_ID, 0, 101))
                .thenThrow(new InvalidInquiryPageRequestException("size must be between 1 and 100"));

        mockMvc.perform(get(URL).param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid paging parameters"));
    }

    @Test
    void listForRentalUnitReturns400WhenTheUnitIdIsNotAUuid() throws Exception {
        mockMvc.perform(get("/api/v1/rental-units/abc/inquiries"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(inquiryService);
    }

    @Test
    void listForRentalUnitReturns400WhenThePageIsNotANumber() throws Exception {
        mockMvc.perform(get(URL).param("page", "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(inquiryService);
    }

// ---- list for a sender ----
    @Test
    void listForSenderReturns200WithAPageUsingTheDefaults() throws Exception {
        when(inquiryService.getInquiriesForSender(SENDER_ID, 0, 20))
                .thenReturn(new PageResponse<>(List.of(response()), 0, 20, 1L, 1));

        mockMvc.perform(get("/api/v1/users/" + SENDER_ID + "/inquiries"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].senderId").value(SENDER_ID.toString()))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void listForSenderPassesThePagingParameters() throws Exception {
        when(inquiryService.getInquiriesForSender(SENDER_ID, 2, 10))
                .thenReturn(new PageResponse<>(List.of(), 2, 10, 0L, 0));

        mockMvc.perform(get("/api/v1/users/" + SENDER_ID + "/inquiries").param("page", "2").param("size", "10"))
                .andExpect(status().isOk());

        verify(inquiryService).getInquiriesForSender(SENDER_ID, 2, 10);
    }

    @Test
    void listForSenderReturns404WhenTheUserDoesNotExist() throws Exception {
        when(inquiryService.getInquiriesForSender(SENDER_ID, 0, 20))
                .thenThrow(new InquirySenderNotFoundException(SENDER_ID));

        mockMvc.perform(get("/api/v1/users/" + SENDER_ID + "/inquiries"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Sender not found"));
    }

    @Test
    void listForSenderReturns400WhenThePagingIsInvalid() throws Exception {
        when(inquiryService.getInquiriesForSender(SENDER_ID, -1, 20))
                .thenThrow(new InvalidInquiryPageRequestException("page must be zero or more"));

        mockMvc.perform(get("/api/v1/users/" + SENDER_ID + "/inquiries").param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid paging parameters"));
    }

    @Test
    void listForSenderReturns400WhenTheSenderIdIsNotAUuid() throws Exception {
        mockMvc.perform(get("/api/v1/users/abc/inquiries"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(inquiryService);
    }

    // ---- change status ----
    private static final String STATUS_URL = "/api/v1/inquiries/" + INQUIRY_ID + "/status";

    @Test
    void changeStatusReturns200WithTheUpdatedInquiry() throws Exception {
        when(inquiryService.changeStatus(eq(INQUIRY_ID), any(ChangeInquiryStatusRequest.class)))
                .thenReturn(new InquiryResponse(INQUIRY_ID, UNIT_ID, SENDER_ID, 2L, "Is the room still available?",
                        Instant.parse("2026-11-27T08:00:00Z"), Instant.parse("2026-11-27T09:00:00Z")));

        mockMvc.perform(patch(STATUS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inquiryStatusId\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(INQUIRY_ID.toString()))
                .andExpect(jsonPath("$.inquiryStatusId").value(2));
    }

    @Test
    void changeStatusReturns400WhenTheStatusIdIsMissing() throws Exception {
        mockMvc.perform(patch(STATUS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.inquiryStatusId").exists());

        verifyNoInteractions(inquiryService);
    }

    @Test
    void changeStatusReturns400WhenTheStatusIdIsNotANumber() throws Exception {
        mockMvc.perform(patch(STATUS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inquiryStatusId\":\"abc\"}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(inquiryService);
    }

    @Test
    void changeStatusReturns400WhenTheInquiryIdIsNotAUuid() throws Exception {
        mockMvc.perform(patch("/api/v1/inquiries/abc/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inquiryStatusId\":2}"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(inquiryService);
    }

    @Test
    void changeStatusReturns404WhenTheInquiryDoesNotExist() throws Exception {
        when(inquiryService.changeStatus(eq(INQUIRY_ID), any(ChangeInquiryStatusRequest.class)))
                .thenThrow(new InquiryNotFoundException(INQUIRY_ID));

        mockMvc.perform(patch(STATUS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inquiryStatusId\":2}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Inquiry not found"));
    }

    @Test
    void changeStatusReturns404WhenTheStatusDoesNotExist() throws Exception {
        when(inquiryService.changeStatus(eq(INQUIRY_ID), any(ChangeInquiryStatusRequest.class)))
                .thenThrow(new InquiryStatusNotFoundException(99999L));

        mockMvc.perform(patch(STATUS_URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"inquiryStatusId\":99999}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Inquiry status not found"));
    }
}
