package propertyrental.platform.identity.api;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import propertyrental.platform.identity.api.controller.UserController;
import propertyrental.platform.identity.api.dto.request.CreateUserRequest;
import propertyrental.platform.identity.api.dto.request.UpdateUserRequest;
import propertyrental.platform.identity.api.dto.request.UpdateUserStatusRequest;
import propertyrental.platform.identity.api.dto.response.UserResponse;
import propertyrental.platform.identity.application.service.UserService;
import propertyrental.platform.identity.domain.InvalidPageRequestException;
import propertyrental.platform.identity.domain.UserAlreadyExistsException;
import propertyrental.platform.identity.domain.UserNotFoundException;
import propertyrental.platform.shared.PageResponse;

@WebMvcTest(UserController.class)
class UserControllerTest {

    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Instant NOW = Instant.parse("2026-11-27T08:00:00Z");
    private static final String BASE = "/api/v1/users";

    private static final String NO_PASSWORD_BODY =
            "{\"fullName\":\"Jane Doe\",\"email\":\"jane@example.com\"}";
    private static final String UPDATE_BODY =
            "{\"fullName\":\"Jane Smith\",\"email\":\"jane@example.com\",\"phoneNumber\":\"0821234567\"}";
    private static final String UPDATE_BLANK_NAME_BODY =
            "{\"fullName\":\"\",\"email\":\"jane@example.com\"}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    private static String createBody(String fullName, String email, String password) {

        return """
                {"fullName":"%s","email":"%s","password":"%s"}
                """.formatted(fullName, email, password);
    }

    private UserResponse response() {

        return new UserResponse(USER_ID, "Jane Doe", "jane@example.com", "0821234567", true, NOW);
    }

    // ---- create ----
    @Test
    void createReturns201AndNeverExposesPasswordData() throws Exception {
        when(userService.createUser(any(CreateUserRequest.class))).thenReturn(response());

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Jane Doe", "jane@example.com", "Secret123!")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(USER_ID.toString()))
                .andExpect(jsonPath("$.email").value("jane@example.com"))
                .andExpect(jsonPath("$.isActive").value(true))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void createReturns400WhenFullNameIsBlank() throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("", "jane@example.com", "Secret123!")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fullName").exists());

        verifyNoInteractions(userService);
    }

    @Test
    void createReturns400WhenEmailIsInvalid() throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Jane Doe", "not-an-email", "Secret123!")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists());

        verifyNoInteractions(userService);
    }

    @Test
    void createReturns400WhenPasswordIsTooShort() throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Jane Doe", "jane@example.com", "short")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());

        verifyNoInteractions(userService);
    }

    @Test
    void createReturns400WhenPasswordIsTooLong() throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Jane Doe", "jane@example.com", "A".repeat(73))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());

        verifyNoInteractions(userService);
    }

    @Test
    void createReturns400WhenPasswordIsMissing() throws Exception {
        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(NO_PASSWORD_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());

        verifyNoInteractions(userService);
    }

    @Test
    void createReturns409WhenTheEmailAlreadyExists() throws Exception {
        when(userService.createUser(any(CreateUserRequest.class)))
                .thenThrow(new UserAlreadyExistsException("jane@example.com"));

        mockMvc.perform(post(BASE)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createBody("Jane Doe", "jane@example.com", "Secret123!")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("User already exists"));
    }

    // ---- get by id ----
    @Test
    void getByIdReturns200() throws Exception {
        when(userService.getUserById(USER_ID)).thenReturn(response());

        mockMvc.perform(get(BASE + "/" + USER_ID))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Jane Doe"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void getByIdReturns404WhenNotFound() throws Exception {
        when(userService.getUserById(USER_ID)).thenThrow(new UserNotFoundException(USER_ID));

        mockMvc.perform(get(BASE + "/" + USER_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("User not found"));
    }

    @Test
    void getByIdReturns400WhenTheIdIsNotAUuid() throws Exception {
        mockMvc.perform(get(BASE + "/abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userService);
    }

    // ---- list ----
    @Test
    void listReturns200WithAPageUsingTheDefaults() throws Exception {
        when(userService.getUsers(0, 20, null))
                .thenReturn(new PageResponse<>(List.of(response()), 0, 20, 1L, 1));

        mockMvc.perform(get(BASE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].email").value("jane@example.com"))
                .andExpect(jsonPath("$.content[0].password").doesNotExist())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void listPassesThePagingAndFilterParameters() throws Exception {
        when(userService.getUsers(1, 5, true))
                .thenReturn(new PageResponse<>(List.of(), 1, 5, 0L, 0));

        mockMvc.perform(get(BASE).param("page", "1").param("size", "5").param("isActive", "true"))
                .andExpect(status().isOk());

        verify(userService).getUsers(1, 5, true);
    }

    @Test
    void listReturns400WhenThePagingIsInvalid() throws Exception {
        when(userService.getUsers(0, 101, null))
                .thenThrow(new InvalidPageRequestException("size must be between 1 and 100"));

        mockMvc.perform(get(BASE).param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid paging parameters"));
    }

    // ---- update ----
    @Test
    void updateReturns200() throws Exception {
        when(userService.updateUser(eq(USER_ID), any(UpdateUserRequest.class))).thenReturn(response());

        mockMvc.perform(put(BASE + "/" + USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_BODY))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(USER_ID.toString()));
    }

    @Test
    void updateReturns400WhenTheBodyIsInvalid() throws Exception {
        mockMvc.perform(put(BASE + "/" + USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_BLANK_NAME_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.fullName").exists());

        verifyNoInteractions(userService);
    }

    @Test
    void updateReturns404WhenNotFound() throws Exception {
        when(userService.updateUser(eq(USER_ID), any(UpdateUserRequest.class)))
                .thenThrow(new UserNotFoundException(USER_ID));

        mockMvc.perform(put(BASE + "/" + USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_BODY))
                .andExpect(status().isNotFound());
    }

    @Test
    void updateReturns409WhenTheEmailBelongsToAnotherUser() throws Exception {
        when(userService.updateUser(eq(USER_ID), any(UpdateUserRequest.class)))
                .thenThrow(new UserAlreadyExistsException("jane@example.com"));

        mockMvc.perform(put(BASE + "/" + USER_ID)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(UPDATE_BODY))
                .andExpect(status().isConflict());
    }

    // ---- status ----
    @Test
    void statusReturns200() throws Exception {
        when(userService.updateUserStatus(eq(USER_ID), any(UpdateUserStatusRequest.class)))
                .thenReturn(new UserResponse(USER_ID, "Jane Doe", "jane@example.com", "0821234567", false, NOW));

        mockMvc.perform(patch(BASE + "/" + USER_ID + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isActive\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isActive").value(false));
    }

    @Test
    void statusReturns400WhenIsActiveIsMissing() throws Exception {
        mockMvc.perform(patch(BASE + "/" + USER_ID + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.isActive").exists());

        verifyNoInteractions(userService);
    }

    @Test
    void statusReturns404WhenNotFound() throws Exception {
        when(userService.updateUserStatus(eq(USER_ID), any(UpdateUserStatusRequest.class)))
                .thenThrow(new UserNotFoundException(USER_ID));

        mockMvc.perform(patch(BASE + "/" + USER_ID + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"isActive\":true}"))
                .andExpect(status().isNotFound());
    }
}