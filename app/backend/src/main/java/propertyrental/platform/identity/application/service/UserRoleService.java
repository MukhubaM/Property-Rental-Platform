package propertyrental.platform.identity.application.service;

import java.util.UUID;
import java.util.Comparator;
import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import propertyrental.platform.identity.api.dto.request.AssignRoleRequest;
import propertyrental.platform.identity.api.dto.response.RoleResponse;
import propertyrental.platform.identity.application.mapper.RoleMapper;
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

@Service
@RequiredArgsConstructor
public class UserRoleService {

    private final UserRoleRepository userRoleRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RoleMapper roleMapper;

    @Transactional
    public RoleResponse assignRole(UUID userId, AssignRoleRequest request) {

        // 404 if the user doesn't exist
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }

        // 404 if the role doesn't exist
        RoleEntity role = roleRepository.findById(request.roleId())
                .orElseThrow(() -> new RoleNotFoundException(request.roleId()));

        // This reject the request (409) if the user already has this role
        UserRoleId id = new UserRoleId(userId, role.getId());
        if (userRoleRepository.existsById(id)) {
            throw new UserRoleAlreadyAssignedException(userId, role.getId());
        }

        userRoleRepository.save(new UserRoleEntity(id));

        return roleMapper.toResponse(role);
    }

    // The roles of a user is sorted by name (an empty list if the user has none)
    @Transactional
    public List<RoleResponse> getRoles(UUID userId) {

        // 404 if the user doesn't exist
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }

        List<Long> roleIds = userRoleRepository.findByIdUserId(userId).stream()
                .map(link -> link.getId().getRoleId())
                .toList();
        if (roleIds.isEmpty()) {

            return List.of();
        }

        return roleRepository.findAllById(roleIds).stream()
                .sorted(Comparator.comparing(RoleEntity::getName, String.CASE_INSENSITIVE_ORDER))
                .map(roleMapper::toResponse)
                .toList();
    }

    @Transactional
    public void removeRole(UUID userId, Long roleId) {

        // 404 if the user doesn't exist
        if (!userRepository.existsById(userId)) {
            throw new UserNotFoundException(userId);
        }
        // 404 if the role doesn't exist
        if (!roleRepository.existsById(roleId)) {
            throw new RoleNotFoundException(roleId);
        }

        // 404 if the user does not have this role
        UserRoleId id = new UserRoleId(userId, roleId);
        if (!userRoleRepository.existsById(id)) {
            throw new UserRoleNotAssignedException(userId, roleId);
        }

        userRoleRepository.deleteById(id);
    }
}