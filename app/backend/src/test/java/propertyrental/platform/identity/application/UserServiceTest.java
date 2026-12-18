package propertyrental.platform.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import propertyrental.platform.identity.api.dto.request.CreateUserRequest;
import propertyrental.platform.identity.api.dto.request.UpdateUserRequest;
import propertyrental.platform.identity.api.dto.request.UpdateUserStatusRequest;
import propertyrental.platform.identity.api.dto.response.UserResponse;
import propertyrental.platform.identity.application.mapper.UserMapper;
import propertyrental.platform.identity.application.service.UserService;
import propertyrental.platform.identity.domain.InvalidPageRequestException;
import propertyrental.platform.identity.domain.UserAlreadyExistsException;
import propertyrental.platform.identity.domain.UserNotFoundException;
import propertyrental.platform.identity.infrastructure.persistence.entity.UserEntity;
import propertyrental.platform.identity.infrastructure.persistence.repository.UserRepository;
import propertyrental.platform.shared.PageResponse;

class UserServiceTest {

    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final Instant NOW = Instant.parse("2026-11-27T08:00:00Z");

    private final UserRepository repository = mock(UserRepository.class);
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final UserService service = new UserService(repository, new UserMapper(), passwordEncoder);

    private UserEntity user(UUID id, String fullName, String email, boolean active) {
        UserEntity entity = new UserEntity();
        entity.setId(id);
        entity.setFullName(fullName);
        entity.setEmail(email);
        entity.setPasswordHash("hash");
        entity.setPhoneNumber("0821234567");
        entity.setActive(active);
        entity.setCreatedAt(NOW);

        return entity;
    }

    // ---- create ----
    @Test
    void createHashesThePasswordAndReturnsTheUser() {
        when(repository.save(any(UserEntity.class))).thenAnswer(invocation -> {
            UserEntity saved = invocation.getArgument(0);
            saved.setId(USER_ID);
            saved.setCreatedAt(NOW);

            return saved;
        });

        UserResponse response = service.createUser(
                new CreateUserRequest("Jane Doe", "jane@example.com", "Secret123!", "0821234567"));

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(repository).save(captor.capture());
        UserEntity saved = captor.getValue();
        assertThat(saved.getPasswordHash()).isNotEqualTo("Secret123!");
        assertThat(passwordEncoder.matches("Secret123!", saved.getPasswordHash())).isTrue();
        assertThat(saved.isActive()).isTrue();
        assertThat(response).isEqualTo(
                new UserResponse(USER_ID, "Jane Doe", "jane@example.com", "0821234567", true, NOW));
    }

    @Test
    void createStoresTheEmailTrimmedAndLowercase() {
        when(repository.save(any(UserEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.createUser(new CreateUserRequest("Jane Doe", "  Jane@Example.COM ", "Secret123!", null));

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(repository).save(captor.capture());
        assertThat(captor.getValue().getEmail()).isEqualTo("jane@example.com");
        verify(repository).existsByEmailIgnoreCase("jane@example.com");
    }

    @Test
    void createThrowsWhenTheEmailAlreadyExists() {
        when(repository.existsByEmailIgnoreCase("jane@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.createUser(
                new CreateUserRequest("Jane Doe", "Jane@Example.com", "Secret123!", null)))
                .isInstanceOf(UserAlreadyExistsException.class)
                .hasMessageContaining("jane@example.com");
        verify(repository, never()).save(any());
    }

    // ---- get by id ----
    @Test
    void getByIdReturnsTheUser() {
        when(repository.findById(USER_ID)).thenReturn(Optional.of(user(USER_ID, "Jane Doe", "jane@example.com", true)));

        assertThat(service.getUserById(USER_ID)).isEqualTo(
                new UserResponse(USER_ID, "Jane Doe", "jane@example.com", "0821234567", true, NOW));
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        when(repository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getUserById(USER_ID))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining(USER_ID.toString());
    }

    // ---- list ----
    @Test
    void getUsersReturnsAPageNewestFirst() {
        when(repository.findAll(any(Pageable.class))).thenReturn(new PageImpl<>(
                List.of(user(USER_ID, "Jane Doe", "jane@example.com", true)), PageRequest.of(0, 20), 1));

        PageResponse<UserResponse> page = service.getUsers(0, 20, null);

        assertThat(page.content()).hasSize(1);
        assertThat(page.page()).isEqualTo(0);
        assertThat(page.size()).isEqualTo(20);
        assertThat(page.totalElements()).isEqualTo(1L);
        assertThat(page.totalPages()).isEqualTo(1);
        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(repository).findAll(captor.capture());
        assertThat(captor.getValue().getSort().getOrderFor("createdAt").getDirection())
                .isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void getUsersAppliesTheIsActiveFilter() {
        when(repository.findByActive(eq(false), any(Pageable.class))).thenReturn(new PageImpl<>(
                List.of(user(USER_ID, "Jane Doe", "jane@example.com", false)), PageRequest.of(0, 20), 1));

        PageResponse<UserResponse> page = service.getUsers(0, 20, false);

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().get(0).isActive()).isFalse();
        verify(repository, never()).findAll(any(Pageable.class));
    }

    @Test
    void getUsersRejectsANegativePage() {
        assertThatThrownBy(() -> service.getUsers(-1, 20, null))
                .isInstanceOf(InvalidPageRequestException.class);
    }

    @Test
    void getUsersRejectsASizeOfZero() {
        assertThatThrownBy(() -> service.getUsers(0, 0, null))
                .isInstanceOf(InvalidPageRequestException.class);
    }

    @Test
    void getUsersRejectsASizeAboveTheMaximum() {
        assertThatThrownBy(() -> service.getUsers(0, 101, null))
                .isInstanceOf(InvalidPageRequestException.class);
    }

    // ---- update ----
    @Test
    void updateSavesAndReturnsTheUpdatedUser() {
        UserEntity entity = user(USER_ID, "Jane Doe", "jane@example.com", true);
        when(repository.findById(USER_ID)).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);

        UserResponse response = service.updateUser(USER_ID,
                new UpdateUserRequest("Jane Smith", "Jane.Smith@Example.com", null));

        assertThat(response.fullName()).isEqualTo("Jane Smith");
        assertThat(response.email()).isEqualTo("jane.smith@example.com");
        assertThat(response.phoneNumber()).isNull();
    }

    @Test
    void updateAllowsTheUsersOwnEmail() {
        UserEntity entity = user(USER_ID, "Jane Doe", "jane@example.com", true);
        when(repository.findById(USER_ID)).thenReturn(Optional.of(entity));
        when(repository.existsByEmailIgnoreCaseAndIdNot("jane@example.com", USER_ID)).thenReturn(false);
        when(repository.save(entity)).thenReturn(entity);

        UserResponse response = service.updateUser(USER_ID,
                new UpdateUserRequest("Jane Doe", "jane@example.com", "0821234567"));

        assertThat(response.email()).isEqualTo("jane@example.com");
    }

    @Test
    void updateThrowsWhenNotFound() {
        when(repository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateUser(USER_ID, new UpdateUserRequest("X", "x@example.com", null)))
                .isInstanceOf(UserNotFoundException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void updateThrowsWhenTheEmailBelongsToAnotherUser() {
        when(repository.findById(USER_ID)).thenReturn(Optional.of(user(USER_ID, "Jane Doe", "jane@example.com", true)));
        when(repository.existsByEmailIgnoreCaseAndIdNot("other@example.com", USER_ID)).thenReturn(true);

        assertThatThrownBy(() -> service.updateUser(USER_ID,
                new UpdateUserRequest("Jane Doe", "other@example.com", null)))
                .isInstanceOf(UserAlreadyExistsException.class);
        verify(repository, never()).save(any());
    }

    // ---- status ----
    @Test
    void updateStatusDeactivatesTheUser() {
        UserEntity entity = user(USER_ID, "Jane Doe", "jane@example.com", true);
        when(repository.findById(USER_ID)).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);

        UserResponse response = service.updateUserStatus(USER_ID, new UpdateUserStatusRequest(false));

        assertThat(response.isActive()).isFalse();
        assertThat(entity.isActive()).isFalse();
    }

    @Test
    void updateStatusIsIdempotent() {
        UserEntity entity = user(USER_ID, "Jane Doe", "jane@example.com", true);
        when(repository.findById(USER_ID)).thenReturn(Optional.of(entity));
        when(repository.save(entity)).thenReturn(entity);

        UserResponse response = service.updateUserStatus(USER_ID, new UpdateUserStatusRequest(true));

        assertThat(response.isActive()).isTrue();
    }

    @Test
    void updateStatusThrowsWhenNotFound() {
        when(repository.findById(USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateUserStatus(USER_ID, new UpdateUserStatusRequest(false)))
                .isInstanceOf(UserNotFoundException.class);
        verify(repository, never()).save(any());
    }
}
