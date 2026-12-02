package propertyrental.platform.identity.application.service;

import java.util.Locale;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import propertyrental.platform.identity.api.dto.request.CreateUserRequest;
import propertyrental.platform.identity.api.dto.request.UpdateUserRequest;
import propertyrental.platform.identity.api.dto.request.UpdateUserStatusRequest;
import propertyrental.platform.identity.api.dto.response.UserResponse;
import propertyrental.platform.identity.application.mapper.UserMapper;
import propertyrental.platform.identity.domain.InvalidPageRequestException;
import propertyrental.platform.identity.domain.UserAlreadyExistsException;
import propertyrental.platform.identity.domain.UserNotFoundException;
import propertyrental.platform.identity.infrastructure.persistence.entity.UserEntity;
import propertyrental.platform.identity.infrastructure.persistence.repository.UserRepository;
import propertyrental.platform.shared.PageResponse;

@Service
@RequiredArgsConstructor
public class UserService {

    private static final int MAX_PAGE_SIZE = 100;

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {

        // Emails are stored trimmed and lowercase
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new UserAlreadyExistsException(email);
        }

        String passwordHash = passwordEncoder.encode(request.password());
        UserEntity saved = userRepository.save(userMapper.toEntity(request, email, passwordHash));

        return userMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public UserResponse getUserById(UUID id) {

        return userMapper.toResponse(findOrThrow(id));
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> getUsers(int page, int size, Boolean isActive) {
        if (page < 0) {
            throw new InvalidPageRequestException("page must be zero or more");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidPageRequestException("size must be between 1 and " + MAX_PAGE_SIZE);
        }

        // Newest first, with the id as a tie-breaker so paging is stable
        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id")));
        Page<UserEntity> users = (isActive == null)
                ? userRepository.findAll(pageable)
                : userRepository.findByActive(isActive, pageable);

        return PageResponse.from(users.map(userMapper::toResponse));
    }

    @Transactional
    public UserResponse updateUser(UUID id, UpdateUserRequest request) {
        UserEntity user = findOrThrow(id);

        //This reject the update (409) if a different user already uses this email
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new UserAlreadyExistsException(email);
        }

        userMapper.updateEntity(user, request, email);

        return userMapper.toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateUserStatus(UUID id, UpdateUserStatusRequest request) {
        UserEntity user = findOrThrow(id);

        // Idempotent (setting the current value still succeeds)
        user.setActive(request.isActive());

        return userMapper.toResponse(userRepository.save(user));
    }

    private UserEntity findOrThrow(UUID id) {

        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    private String normalizeEmail(String email) {

        return email.trim().toLowerCase(Locale.ROOT);
    }
}