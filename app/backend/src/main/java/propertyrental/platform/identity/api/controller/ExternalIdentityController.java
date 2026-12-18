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

import propertyrental.platform.identity.api.dto.request.LinkExternalIdentityRequest;
import propertyrental.platform.identity.api.dto.response.ExternalIdentityResponse;
import propertyrental.platform.identity.application.service.ExternalIdentityService;

@RestController
@RequestMapping("/api/v1/users/{userId}/external-identities")
@RequiredArgsConstructor
public class ExternalIdentityController {

    private final ExternalIdentityService externalIdentityService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ExternalIdentityResponse linkIdentity(@PathVariable("userId")
                                                 UUID userId,
                                                 @Valid @RequestBody
                                                 LinkExternalIdentityRequest request) {

        return externalIdentityService.linkIdentity(userId, request);
    }

    @GetMapping
    public List<ExternalIdentityResponse> getIdentities(@PathVariable("userId") UUID userId) {

        return externalIdentityService.getIdentities(userId);
    }

    @DeleteMapping("/{identityId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeIdentity(@PathVariable("userId")
                               UUID userId,
                               @PathVariable("identityId")
                               UUID identityId) {

        externalIdentityService.removeIdentity(userId, identityId);
    }
}
