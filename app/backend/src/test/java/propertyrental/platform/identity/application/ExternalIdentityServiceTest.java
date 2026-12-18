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
import java.util.List;
import java.util.Optional;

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
import propertyrental.platform.identity.domain.ExternalIdentityNotFoundException;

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

    // ---- list ----
    @Test
    void getIdentitiesReturnsTheUsersIdentitiesInTheRepositoryOrder() {
        ExternalIdentityEntity google = new ExternalIdentityEntity();
        google.setId(IDENTITY_ID);
        google.setUserId(USER_ID);
        google.setProvider("GOOGLE");
        google.setProviderSubject("1234567890");
        google.setCreatedAt(NOW);

        ExternalIdentityEntity github = new ExternalIdentityEntity();
        github.setId(UUID.fromString("33333333-3333-3333-3333-333333333333"));
        github.setUserId(USER_ID);
        github.setProvider("GITHUB");
        github.setProviderSubject("octocat");
        github.setCreatedAt(NOW.plusSeconds(60));

        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(identityRepository.findByUserIdOrderByCreatedAtAsc(USER_ID)).thenReturn(List.of(google, github));

        assertThat(service.getIdentities(USER_ID))
                .extracting(ExternalIdentityResponse::provider)
                .containsExactly("GOOGLE", "GITHUB");
        assertThat(service.getIdentities(USER_ID).get(0)).isEqualTo(
                new ExternalIdentityResponse(IDENTITY_ID, USER_ID, "GOOGLE", "1234567890", NOW));
    }

    @Test
    void getIdentitiesReturnsAnEmptyListWhenNoneAreLinked() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(identityRepository.findByUserIdOrderByCreatedAtAsc(USER_ID)).thenReturn(List.of());

        assertThat(service.getIdentities(USER_ID)).isEmpty();
    }

    @Test
    void getIdentitiesThrowsWhenTheUserDoesNotExist() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.getIdentities(USER_ID))
                .isInstanceOf(UserNotFoundException.class);
        verify(identityRepository, never()).findByUserIdOrderByCreatedAtAsc(any());
    }

    // ---- remove ----
    @Test
    void removeDeletesTheIdentityOfTheUser() {
        ExternalIdentityEntity identity = new ExternalIdentityEntity();
        identity.setId(IDENTITY_ID);
        identity.setUserId(USER_ID);
        identity.setProvider("GOOGLE");
        identity.setProviderSubject("1234567890");

        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(identityRepository.findByIdAndUserId(IDENTITY_ID, USER_ID)).thenReturn(Optional.of(identity));

        service.removeIdentity(USER_ID, IDENTITY_ID);

        verify(identityRepository).delete(identity);
    }

    @Test
    void removeThrowsWhenTheUserDoesNotExist() {
        when(userRepository.existsById(USER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.removeIdentity(USER_ID, IDENTITY_ID))
                .isInstanceOf(UserNotFoundException.class);
        verify(identityRepository, never()).delete(any());
    }

    @Test
    void removeThrowsWhenTheIdentityDoesNotExistOrBelongsToAnotherUser() {
        when(userRepository.existsById(USER_ID)).thenReturn(true);
        when(identityRepository.findByIdAndUserId(IDENTITY_ID, USER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.removeIdentity(USER_ID, IDENTITY_ID))
                .isInstanceOf(ExternalIdentityNotFoundException.class)
                .hasMessageContaining(IDENTITY_ID.toString());
        verify(identityRepository, never()).delete(any());
    }
}