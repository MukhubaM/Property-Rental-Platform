package propertyrental.platform.inquiry.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

import java.time.Instant;
import java.util.UUID;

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
}
