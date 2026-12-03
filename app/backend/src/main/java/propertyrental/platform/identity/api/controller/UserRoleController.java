package propertyrental.platform.identity.api.controller;

import jakarta.validation.Valid;

import java.util.UUID;
import java.util.List;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;

import propertyrental.platform.identity.api.dto.request.AssignRoleRequest;
import propertyrental.platform.identity.api.dto.response.RoleResponse;
import propertyrental.platform.identity.application.service.UserRoleService;

@RestController
@RequestMapping("/api/v1/users/{userId}/roles")
@RequiredArgsConstructor
public class UserRoleController {

    private final UserRoleService userRoleService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RoleResponse assignRole(@PathVariable("userId")
                                   UUID userId,
                                   @Valid @RequestBody
                                   AssignRoleRequest request) {

        return userRoleService.assignRole(userId, request);
    }

    @GetMapping
    public List<RoleResponse> getRoles(@PathVariable("userId") UUID userId) {

        return userRoleService.getRoles(userId);
    }

    @DeleteMapping("/{roleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeRole(@PathVariable("userId")
                           UUID userId,
                           @PathVariable("roleId")
                           Long roleId) {

        userRoleService.removeRole(userId, roleId);
    }
}