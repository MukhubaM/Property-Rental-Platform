package propertyrental.platform.identity.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import propertyrental.platform.identity.api.dto.request.LinkExternalIdentityRequest;
import propertyrental.platform.identity.api.dto.response.ExternalIdentityResponse;
import propertyrental.platform.identity.application.mapper.ExternalIdentityMapper;
import propertyrental.platform.identity.application.service.ExternalIdentityService;
import propertyrental.platform.identity.domain.ExternalIdentityAlreadyLinkedException;
import propertyrental.platform.identity.domain.UserNotFoundException;
import propertyrental.platform.identity.infrastructure.persistence.entity.ExternalIdentityEntity;
import propertyrental.platform.identity.infrastructure.persistence.repository.ExternalIdentityRepository;
import propertyrental.platform.identity.infrastructure.persistence.repository.UserRepository;

class ExternalIdentityServiceTest {

    private static final UUID USER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID IDENTITY_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final Instant NOW = Instant.parse("2026-11-27T08:00:00Z");

    private final ExternalIdentityRepository identityRepository = mock(ExternalIdentityRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final ExternalIdentityService service =
            new ExternalIdentityService(identityRepository, userRepository, new ExternalIdentityMapper());

    @Test
    void linkSavesAndReturnsTheIdentity() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(identityRepository.save(any(ExternalIdentityEntity.class))).thenAnswer(invocation -> {
            ExternalIdentityEntity saved = invocation.getArgument(0);
            saved.setId(IDENTITY_ID);
            saved.setCreatedAt(NOW);

            return saved;
        });

        ExternalIdentityResponse response =
                service.linkIdentity(USER_ID, new LinkExternalIdentityRequest("GOOGLE", "1234567890"));

        assertThat(response).isEqualTo(
                new ExternalIdentityResponse(IDENTITY_ID, USER_ID, "GOOGLE", "1234567890", NOW));
    }

    @Test
    void linkStoresTheProviderUppercaseAndTrimmedAndTheSubjectTrimmed() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(identityRepository.save(any(ExternalIdentityEntity.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.linkIdentity(USER_ID, new LinkExternalIdentityRequest("  google ", "  AbC123  "));

        ArgumentCaptor<ExternalIdentityEntity> captor = ArgumentCaptor.forClass(ExternalIdentityEntity.class);
        verify(identityRepository).save(captor.capture());
        assertThat(captor.getValue().getProvider()).isEqualTo("GOOGLE");
        assertThat(captor.getValue().getProviderSubject()).isEqualTo("AbC123");
        assertThat(captor.getValue().getUserId()).isEqualTo(USER_ID);
        verify(identityRepository).existsByProviderAndProviderSubject("GOOGLE", "AbC123");
    }

    @Test
    void linkThrowsWhenTheUserDoesNotExist() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.linkIdentity(USER_ID, new LinkExternalIdentityRequest("GOOGLE", "1")))
                .isInstanceOf(UserNotFoundException.class);
        verify(identityRepository, never()).save(any());
    }

    @Test
    void linkThrowsWhenTheIdentityIsAlreadyLinked() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(identityRepository.existsByProviderAndProviderSubject("GOOGLE", "1")).thenReturn(true);

        assertThatThrownBy(() -> service.linkIdentity(USER_ID, new LinkExternalIdentityRequest("google", "1")))
                .isInstanceOf(ExternalIdentityAlreadyLinkedException.class)
                .hasMessageContaining("GOOGLE");
        verify(identityRepository, never()).save(any());
    }
}