package propertyrental.platform.identity.application.service;

import java.util.UUID;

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
}