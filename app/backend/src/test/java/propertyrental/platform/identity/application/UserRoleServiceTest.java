package propertyrental.platform.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import propertyrental.platform.identity.api.dto.request.AssignRoleRequest;
import propertyrental.platform.identity.api.dto.response.RoleResponse;
import propertyrental.platform.identity.application.mapper.RoleMapper;
import propertyrental.platform.identity.application.service.UserRoleService;
import propertyrental.platform.identity.domain.RoleNotFoundException;
import propertyrental.platform.identity.domain.UserNotFoundException;
import propertyrental.platform.identity.domain.UserRoleAlreadyAssignedException;
import propertyrental.platform.identity.infrastructure.persistence.entity.RoleEntity;
import propertyrental.platform.identity.infrastructure.persistence.entity.UserRoleEntity;
import propertyrental.platform.identity.infrastructure.persistence.entity.UserRoleId;
import propertyrental.platform.identity.infrastructure.persistence.repository.RoleRepository;
import propertyrental.platform.identity.infrastructure.persistence.repository.UserRepository;
import propertyrental.platform.identity.infrastructure.persistence.repository.UserRoleRepository;
import propertyrental.platform.identity.domain.UserRoleNotAssignedException;

class UserRoleServiceTest {

    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Long ROLE_ID = 2L;

    private final UserRoleRepository userRoleRepository = mock(UserRoleRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final UserRoleService service =
            new UserRoleService(userRoleRepository, userRepository, roleRepository, new RoleMapper());

    private RoleEntity role() {
        RoleEntity role = new RoleEntity();
        role.setId(ROLE_ID);
        role.setCode("PROPERTY_OWNER");
        role.setName("Property Owner");

        return role;
    }

    @Test
    void assignSavesTheLinkAndReturnsTheRole() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(roleRepository.findById(ROLE_ID)).thenReturn(Optional.of(role()));
        when(userRoleRepository.existsById(new UserRoleId(USER_ID, ROLE_ID))).thenReturn(false);

        RoleResponse response = service.assignRole(USER_ID, new AssignRoleRequest(ROLE_ID));

        assertThat(response).isEqualTo(new RoleResponse(ROLE_ID, "PROPERTY_OWNER", "Property Owner"));
        ArgumentCaptor<UserRoleEntity> saved = ArgumentCaptor.forClass(UserRoleEntity.class);
        verify(userRoleRepository).save(saved.capture());
        assertThat(saved.getValue().getId()).isEqualTo(new UserRoleId(USER_ID, ROLE_ID));
    }

    @Test
    void assignThrowsWhenTheUserDoesNotExist() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.assignRole(USER_ID, new AssignRoleRequest(ROLE_ID)))
                .isInstanceOf(UserNotFoundException.class);
        verify(userRoleRepository, never()).save(any());
    }

    @Test
    void assignThrowsWhenTheRoleDoesNotExist() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(roleRepository.findById(ROLE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.assignRole(USER_ID, new AssignRoleRequest(ROLE_ID)))
                .isInstanceOf(RoleNotFoundException.class);
        verify(userRoleRepository, never()).save(any());
    }

    @Test
    void assignThrowsWhenTheUserAlreadyHasTheRole() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(roleRepository.findById(ROLE_ID)).thenReturn(Optional.of(role()));
        when(userRoleRepository.existsById(new UserRoleId(USER_ID, ROLE_ID))).thenReturn(true);

        assertThatThrownBy(() -> service.assignRole(USER_ID, new AssignRoleRequest(ROLE_ID)))
                .isInstanceOf(UserRoleAlreadyAssignedException.class);
        verify(userRoleRepository, never()).save(any());
    }

    // ---- list ----
    @Test
    void getRolesReturnsTheRolesSortedByName() {
        RoleEntity tenant = new RoleEntity();
        tenant.setId(1L);
        tenant.setCode("TENANT");
        tenant.setName("Tenant");

        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(userRoleRepository.findByIdUserId(USER_ID)).thenReturn(List.of(
                new UserRoleEntity(new UserRoleId(USER_ID, 1L)),
                new UserRoleEntity(new UserRoleId(USER_ID, ROLE_ID))));
        when(roleRepository.findAllById(any())).thenReturn(List.of(tenant, role()));

        assertThat(service.getRoles(USER_ID)).containsExactly(
                new RoleResponse(ROLE_ID, "PROPERTY_OWNER", "Property Owner"),
                new RoleResponse(1L, "TENANT", "Tenant"));
    }

    @Test
    void getRolesReturnsAnEmptyListWhenTheUserHasNoRoles() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(userRoleRepository.findByIdUserId(USER_ID)).thenReturn(List.of());

        assertThat(service.getRoles(USER_ID)).isEmpty();
        verify(roleRepository, never()).findAllById(any());
    }

    @Test
    void getRolesThrowsWhenTheUserDoesNotExist() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.getRoles(USER_ID))
                .isInstanceOf(UserNotFoundException.class);
        verify(userRoleRepository, never()).findByIdUserId(any());
    }

    // ---- remove ----
    @Test
    void removeDeletesTheLink() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(roleRepository.existsById(ROLE_ID)).thenReturn(true);
        when(userRoleRepository.existsById(new UserRoleId(USER_ID, ROLE_ID))).thenReturn(true);

        service.removeRole(USER_ID, ROLE_ID);

        verify(userRoleRepository).deleteById(new UserRoleId(USER_ID, ROLE_ID));
    }

    @Test
    void removeThrowsWhenTheUserDoesNotExist() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.removeRole(USER_ID, ROLE_ID))
                .isInstanceOf(UserNotFoundException.class);
        verify(userRoleRepository, never()).deleteById(any());
    }

    @Test
    void removeThrowsWhenTheRoleDoesNotExist() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(roleRepository.existsById(ROLE_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.removeRole(USER_ID, ROLE_ID))
                .isInstanceOf(RoleNotFoundException.class);
        verify(userRoleRepository, never()).deleteById(any());
    }

    @Test
    void removeThrowsWhenTheUserDoesNotHaveTheRole() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(roleRepository.existsById(ROLE_ID)).thenReturn(true);
        when(userRoleRepository.existsById(new UserRoleId(USER_ID, ROLE_ID))).thenReturn(false);

        assertThatThrownBy(() -> service.removeRole(USER_ID, ROLE_ID))
                .isInstanceOf(UserRoleNotAssignedException.class);
        verify(userRoleRepository, never()).deleteById(any());
    }
}