package propertyrental.platform.identity.api.controller;

import jakarta.validation.Valid;

import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import propertyrental.platform.identity.api.dto.request.CreateUserRequest;
import propertyrental.platform.identity.api.dto.request.UpdateUserRequest;
import propertyrental.platform.identity.api.dto.request.UpdateUserStatusRequest;
import propertyrental.platform.identity.api.dto.response.UserResponse;
import propertyrental.platform.identity.application.service.UserService;
import propertyrental.platform.shared.PageResponse;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createUser(@Valid @RequestBody CreateUserRequest request) {

        return userService.createUser(request);
    }

    @GetMapping("/{id}")
    public UserResponse getUser(@PathVariable("id") UUID id) {

        return userService.getUserById(id);
    }

    @GetMapping
    public PageResponse<UserResponse> getUsers(
            @RequestParam(name = "page", defaultValue = "0")
            int page,
            @RequestParam(name = "size", defaultValue = "20")
            int size,
            @RequestParam(name = "isActive", required = false)
            Boolean isActive) {

        return userService.getUsers(page, size, isActive);
    }

    @PutMapping("/{id}")
    public UserResponse updateUser(@PathVariable("id")
                                   UUID id,
                                   @Valid @RequestBody
                                   UpdateUserRequest request) {

        return userService.updateUser(id, request);
    }

    @PatchMapping("/{id}/status")
    public UserResponse updateUserStatus(@PathVariable("id")
                                         UUID id,
                                         @Valid @RequestBody
                                         UpdateUserStatusRequest request) {

        return userService.updateUserStatus(id, request);
    }
}
