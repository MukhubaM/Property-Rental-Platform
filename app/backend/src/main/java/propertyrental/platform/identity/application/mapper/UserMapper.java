package propertyrental.platform.identity.application.mapper;

import org.springframework.stereotype.Component;

import propertyrental.platform.identity.api.dto.request.CreateUserRequest;
import propertyrental.platform.identity.api.dto.request.UpdateUserRequest;
import propertyrental.platform.identity.api.dto.response.UserResponse;
import propertyrental.platform.identity.infrastructure.persistence.entity.UserEntity;

@Component
public class UserMapper {

    // Service passes in the normalised email and the hashed password
    public UserEntity toEntity(CreateUserRequest request, String email, String passwordHash) {
        UserEntity user = new UserEntity();
        user.setFullName(request.fullName());
        user.setEmail(email);
        user.setPasswordHash(passwordHash);
        user.setPhoneNumber(request.phoneNumber());
        user.setActive(true);

        return user;
    }

    public void updateEntity(UserEntity user, UpdateUserRequest request, String email) {
        user.setFullName(request.fullName());
        user.setEmail(email);
        user.setPhoneNumber(request.phoneNumber());
    }

    public UserResponse toResponse(UserEntity user) {

        return new UserResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getPhoneNumber(),
                user.isActive(),
                user.getCreatedAt());
    }
}
