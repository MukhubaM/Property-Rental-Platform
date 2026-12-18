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

import java.util.UUID;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import propertyrental.platform.identity.api.controller.UserRoleController;
import propertyrental.platform.identity.api.dto.request.AssignRoleRequest;
import propertyrental.platform.identity.api.dto.response.RoleResponse;
import propertyrental.platform.identity.application.service.UserRoleService;
import propertyrental.platform.identity.domain.RoleNotFoundException;
import propertyrental.platform.identity.domain.UserNotFoundException;
import propertyrental.platform.identity.domain.UserRoleAlreadyAssignedException;
import propertyrental.platform.identity.domain.UserRoleNotAssignedException;

@WebMvcTest(UserRoleController.class)
class UserRoleControllerTest {

    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final String URL = "/api/v1/users/" + USER_ID + "/roles";
    private static final String VALID_BODY = "{\"roleId\":2}";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRoleService userRoleService;

    @Test
    void assignReturns201WithTheAssignedRole() throws Exception {
        when(userRoleService.assignRole(eq(USER_ID), any(AssignRoleRequest.class)))
                .thenReturn(new RoleResponse(2L, "PROPERTY_OWNER", "Property Owner"));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.code").value("PROPERTY_OWNER"))
                .andExpect(jsonPath("$.name").value("Property Owner"));
    }

    @Test
    void assignReturns400WhenRoleIdIsMissing() throws Exception {
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.roleId").exists());

        verifyNoInteractions(userRoleService);
    }

    @Test
    void assignReturns400WhenTheUserIdIsNotAUuid() throws Exception {
        mockMvc.perform(post("/api/v1/users/abc/roles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userRoleService);
    }

    @Test
    void assignReturns404WhenTheUserDoesNotExist() throws Exception {
        when(userRoleService.assignRole(eq(USER_ID), any(AssignRoleRequest.class)))
                .thenThrow(new UserNotFoundException(USER_ID));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("User not found"));
    }

    @Test
    void assignReturns404WhenTheRoleDoesNotExist() throws Exception {
        when(userRoleService.assignRole(eq(USER_ID), any(AssignRoleRequest.class)))
                .thenThrow(new RoleNotFoundException(2L));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Role not found"));
    }

    @Test
    void assignReturns409WhenTheUserAlreadyHasTheRole() throws Exception {
        when(userRoleService.assignRole(eq(USER_ID), any(AssignRoleRequest.class)))
                .thenThrow(new UserRoleAlreadyAssignedException(USER_ID, 2L));

        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Role already assigned"));
    }

    // ---- list ----
    @Test
    void listReturns200WithTheRoles() throws Exception {
        when(userRoleService.getRoles(USER_ID)).thenReturn(List.of(
                new RoleResponse(2L, "PROPERTY_OWNER", "Property Owner"),
                new RoleResponse(1L, "TENANT", "Tenant")));

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].code").value("PROPERTY_OWNER"))
                .andExpect(jsonPath("$[1].code").value("TENANT"));
    }

    @Test
    void listReturns200WithAnEmptyListWhenTheUserHasNoRoles() throws Exception {
        when(userRoleService.getRoles(USER_ID)).thenReturn(List.of());

        mockMvc.perform(get(URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void listReturns404WhenTheUserDoesNotExist() throws Exception {
        when(userRoleService.getRoles(USER_ID)).thenThrow(new UserNotFoundException(USER_ID));

        mockMvc.perform(get(URL))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("User not found"));
    }

    @Test
    void listReturns400WhenTheUserIdIsNotAUuid() throws Exception {
        mockMvc.perform(get("/api/v1/users/abc/roles"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userRoleService);
    }

    // ---- remove ----
    @Test
    void removeReturns204WithNoBody() throws Exception {
        mockMvc.perform(delete(URL + "/2"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));
    }

    @Test
    void removeReturns404WhenTheUserDoesNotExist() throws Exception {
        doThrow(new UserNotFoundException(USER_ID)).when(userRoleService).removeRole(USER_ID, 2L);

        mockMvc.perform(delete(URL + "/2"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("User not found"));
    }

    @Test
    void removeReturns404WhenTheRoleDoesNotExist() throws Exception {
        doThrow(new RoleNotFoundException(99999L)).when(userRoleService).removeRole(USER_ID, 99999L);

        mockMvc.perform(delete(URL + "/99999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Role not found"));
    }

    @Test
    void removeReturns404WhenTheUserDoesNotHaveTheRole() throws Exception {
        doThrow(new UserRoleNotAssignedException(USER_ID, 2L)).when(userRoleService).removeRole(USER_ID, 2L);

        mockMvc.perform(delete(URL + "/2"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Role not assigned"));
    }

    @Test
    void removeReturns400WhenTheUserIdIsNotAUuid() throws Exception {
        mockMvc.perform(delete("/api/v1/users/abc/roles/2"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userRoleService);
    }

    @Test
    void removeReturns400WhenTheRoleIdIsNotANumber() throws Exception {
        mockMvc.perform(delete(URL + "/abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(userRoleService);
    }
}