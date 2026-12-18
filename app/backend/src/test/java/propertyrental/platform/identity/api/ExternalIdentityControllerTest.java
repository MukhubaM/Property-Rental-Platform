package propertyrental.platform.identity.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import java.time.Instant;
import java.util.UUID;
import java.util.List;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import propertyrental.platform.identity.api.controller.ExternalIdentityController;
import propertyrental.platform.identity.api.dto.request.LinkExternalIdentityRequest;
import propertyrental.platform.identity.api.dto.response.ExternalIdentityResponse;
import propertyrental.platform.identity.application.service.ExternalIdentityService;
import propertyrental.platform.identity.domain.ExternalIdentityAlreadyLinkedException;
import propertyrental.platform.identity.domain.UserNotFoundException;
import propertyrental.platform.identity.domain.ExternalIdentityNotFoundException;

@WebMvcTest(ExternalIdentityController.class)
class ExternalIdentityControllerTest {

    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID IDENTITY_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final String URL = "/api/v1/users/" + USER_ID + "/external-identities";
    private static final String VALID_BODY = "{\"provider\":\"GOOGLE\",\"providerSubject\":\"1234567890\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ExternalIdentityService externalIdentityService;

    private static String body(String provider, String subject) {
        return "{\"provider\":\"" + provider + "\",\"providerSubject\":\"" + subject + "\"}";
    }

    @Test
    void linkReturns201WithTheLinkedIdentity() throws Exception {
        when(externalIdentityService.linkIdentity(eq(USER_ID), any(LinkExternalIdentityRequest.class)))
                .thenReturn(new ExternalIdentityResponse(IDENTITY_ID, USER_ID, "GOOGLE", "1234567890",
                        Instant.parse("2026-11-27T08:00:00Z")));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(IDENTITY_ID.toString()))
                .andExpect(jsonPath("$.userId").value(USER_ID.toString()))
                .andExpect(jsonPath("$.provider").value("GOOGLE"))
                .andExpect(jsonPath("$.providerSubject").value("1234567890"));
    }

    @Test
    void linkReturns400WhenTheProviderIsBlank() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("", "1234567890")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.provider").exists());

        verifyNoInteractions(externalIdentityService);
    }

    @Test
    void linkReturns400WhenTheSubjectIsBlank() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("GOOGLE", "")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.providerSubject").exists());

        verifyNoInteractions(externalIdentityService);
    }

    @Test
    void linkReturns400WhenTheProviderIsTooLong() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("A".repeat(51), "1234567890")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.provider").exists());

        verifyNoInteractions(externalIdentityService);
    }

    @Test
    void linkReturns400WhenTheSubjectIsTooLong() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("GOOGLE", "A".repeat(256))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.providerSubject").exists());

        verifyNoInteractions(externalIdentityService);
    }

    @Test
    void linkReturns400WhenTheUserIdIsNotAUuid() throws Exception {
        mockMvc.perform(post("/api/v1/users/abc/external-identities")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(externalIdentityService);
    }

    @Test
    void linkReturns404WhenTheUserDoesNotExist() throws Exception {
        when(externalIdentityService.linkIdentity(eq(USER_ID), any(LinkExternalIdentityRequest.class)))
                .thenThrow(new UserNotFoundException(USER_ID));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("User not found"));
    }

    @Test
    void linkReturns409WhenTheIdentityIsAlreadyLinked() throws Exception {
        when(externalIdentityService.linkIdentity(eq(USER_ID), any(LinkExternalIdentityRequest.class)))
                .thenThrow(new ExternalIdentityAlreadyLinkedException("GOOGLE"));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("External identity already linked"));
    }

    // ---- list ----

    @Test
    void listReturns200WithTheIdentities() throws Exception {
        when(externalIdentityService.getIdentities(USER_ID)).thenReturn(List.of(
                new ExternalIdentityResponse(IDENTITY_ID, USER_ID, "GOOGLE", "1234567890",
                        Instant.parse("2026-11-27T08:00:00Z"))));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(IDENTITY_ID.toString()))
                .andExpect(jsonPath("$[0].provider").value("GOOGLE"))
                .andExpect(jsonPath("$[0].providerSubject").value("1234567890"))
                .andExpect(jsonPath("$[0].createdAt").exists());
    }

    @Test
    void listReturns200WithAnEmptyListWhenNoneAreLinked() throws Exception {
        when(externalIdentityService.getIdentities(USER_ID)).thenReturn(List.of());

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void listReturns404WhenTheUserDoesNotExist() throws Exception {
        when(externalIdentityService.getIdentities(USER_ID)).thenThrow(new UserNotFoundException(USER_ID));

        mockMvc.perform(get(URL))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("User not found"));
    }

    @Test
    void listReturns400WhenTheUserIdIsNotAUuid() throws Exception {
        mockMvc.perform(get("/api/v1/users/abc/external-identities"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(externalIdentityService);
    }

    // ---- remove ----
    @Test
    void removeReturns204WithNoBody() throws Exception {
        mockMvc.perform(delete(URL + "/" + IDENTITY_ID))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    @Test
    void removeReturns404WhenTheUserDoesNotExist() throws Exception {
        doThrow(new UserNotFoundException(USER_ID))
                .when(externalIdentityService).removeIdentity(USER_ID, IDENTITY_ID);

        mockMvc.perform(delete(URL + "/" + IDENTITY_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("User not found"));
    }

    @Test
    void removeReturns404WhenTheIdentityIsNotFound() throws Exception {
        doThrow(new ExternalIdentityNotFoundException(IDENTITY_ID))
                .when(externalIdentityService).removeIdentity(USER_ID, IDENTITY_ID);

        mockMvc.perform(delete(URL + "/" + IDENTITY_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("External identity not found"));
    }

    @Test
    void removeReturns400WhenTheUserIdIsNotAUuid() throws Exception {
        mockMvc.perform(delete("/api/v1/users/abc/external-identities/" + IDENTITY_ID))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(externalIdentityService);
    }

    @Test
    void removeReturns400WhenTheIdentityIdIsNotAUuid() throws Exception {
        mockMvc.perform(delete(URL + "/abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(externalIdentityService);
    }
}