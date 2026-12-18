package propertyrental.platform.inquiry.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import propertyrental.platform.identity.infrastructure.persistence.entity.UserEntity;
import propertyrental.platform.identity.infrastructure.persistence.repository.UserRepository;
import propertyrental.platform.inquiry.api.dto.request.CreateInquiryRequest;
import propertyrental.platform.inquiry.api.dto.response.InquiryResponse;
import propertyrental.platform.inquiry.application.mapper.InquiryMapper;
import propertyrental.platform.inquiry.application.service.InquiryService;
import propertyrental.platform.inquiry.domain.InquiryRentalUnitNotFoundException;
import propertyrental.platform.inquiry.domain.InquirySenderInactiveException;
import propertyrental.platform.inquiry.domain.InquirySenderNotFoundException;
import propertyrental.platform.inquiry.infrastructure.persistence.entity.InquiryEntity;
import propertyrental.platform.inquiry.infrastructure.persistence.entity.InquiryStatusEntity;
import propertyrental.platform.inquiry.infrastructure.persistence.repository.InquiryRepository;
import propertyrental.platform.inquiry.infrastructure.persistence.repository.InquiryStatusRepository;
import propertyrental.platform.listing.infrastructure.persistence.repository.RentalUnitRepository;
import propertyrental.platform.inquiry.domain.InquiryNotFoundException;
import propertyrental.platform.inquiry.domain.InvalidInquiryPageRequestException;
import propertyrental.platform.shared.PageResponse;
import propertyrental.platform.inquiry.api.dto.request.ChangeInquiryStatusRequest;
import propertyrental.platform.inquiry.domain.InquiryStatusNotFoundException;

class InquiryServiceTest {

    private static final UUID UNIT_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID SENDER_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID INQUIRY_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final Long INITIAL_STATUS_ID = 1L;

    // Keep in sync with INITIAL_STATUS_CODE in InquiryService
    private static final String INITIAL_STATUS_CODE = "NEW";
    private static final Instant NOW = Instant.parse("2026-11-27T08:00:00Z");

    private final InquiryRepository inquiryRepository = mock(InquiryRepository.class);
    private final RentalUnitRepository rentalUnitRepository = mock(RentalUnitRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final InquiryStatusRepository inquiryStatusRepository = mock(InquiryStatusRepository.class);
    private final InquiryService service = new InquiryService(
            inquiryRepository, rentalUnitRepository, userRepository, inquiryStatusRepository, new InquiryMapper());

    private UserEntity sender(boolean active) {
        UserEntity user = new UserEntity();
        user.setId(SENDER_ID);
        user.setActive(active);

        return user;
    }

    private void unitSenderAndStatusExist() {
        InquiryStatusEntity initial = new InquiryStatusEntity();
        initial.setId(INITIAL_STATUS_ID);
        initial.setCode(INITIAL_STATUS_CODE);
        initial.setName("New");

        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);
        when(userRepository.findById(SENDER_ID)).thenReturn(Optional.of(sender(true)));
        when(inquiryStatusRepository.findByCode(INITIAL_STATUS_CODE)).thenReturn(Optional.of(initial));
        when(inquiryRepository.save(any(InquiryEntity.class))).thenAnswer(invocation -> {
            InquiryEntity saved = invocation.getArgument(0);
            saved.setId(INQUIRY_ID);
            saved.setCreatedAt(NOW);
            saved.setUpdatedAt(NOW);

            return saved;
        });
    }

    @Test
    void sendSavesTheInquiryWithTheInitialStatus() {
        unitSenderAndStatusExist();

        InquiryResponse response = service.sendInquiry(UNIT_ID,
                new CreateInquiryRequest(SENDER_ID, "Is the room still available?"));

        assertThat(response).isEqualTo(new InquiryResponse(INQUIRY_ID, UNIT_ID, SENDER_ID, INITIAL_STATUS_ID,
                "Is the room still available?", NOW, NOW));
    }

    @Test
    void sendStoresTheMessageTrimmed() {
        unitSenderAndStatusExist();

        service.sendInquiry(UNIT_ID, new CreateInquiryRequest(SENDER_ID, "  Hello there  "));

        ArgumentCaptor<InquiryEntity> captor = ArgumentCaptor.forClass(InquiryEntity.class);
        verify(inquiryRepository).save(captor.capture());
        assertThat(captor.getValue().getMessage()).isEqualTo("Hello there");
        assertThat(captor.getValue().getRentalUnitId()).isEqualTo(UNIT_ID);
        assertThat(captor.getValue().getSenderId()).isEqualTo(SENDER_ID);
    }

    @Test
    void sendThrowsWhenTheRentalUnitDoesNotExist() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.sendInquiry(UNIT_ID, new CreateInquiryRequest(SENDER_ID, "Hello")))
                .isInstanceOf(InquiryRentalUnitNotFoundException.class)
                .hasMessageContaining(UNIT_ID.toString());
        verify(inquiryRepository, never()).save(any());
    }

    @Test
    void sendThrowsWhenTheSenderDoesNotExist() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);
        when(userRepository.findById(SENDER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.sendInquiry(UNIT_ID, new CreateInquiryRequest(SENDER_ID, "Hello")))
                .isInstanceOf(InquirySenderNotFoundException.class)
                .hasMessageContaining(SENDER_ID.toString());
        verify(inquiryRepository, never()).save(any());
    }

    @Test
    void sendThrowsWhenTheSenderIsNotActive() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);
        when(userRepository.findById(SENDER_ID)).thenReturn(Optional.of(sender(false)));

        assertThatThrownBy(() -> service.sendInquiry(UNIT_ID, new CreateInquiryRequest(SENDER_ID, "Hello")))
                .isInstanceOf(InquirySenderInactiveException.class);
        verify(inquiryRepository, never()).save(any());
    }

    @Test
    void sendThrowsWhenTheInitialStatusIsMissing() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);
        when(userRepository.findById(SENDER_ID)).thenReturn(Optional.of(sender(true)));
        when(inquiryStatusRepository.findByCode(INITIAL_STATUS_CODE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.sendInquiry(UNIT_ID, new CreateInquiryRequest(SENDER_ID, "Hello")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(INITIAL_STATUS_CODE);
        verify(inquiryRepository, never()).save(any());
    }

    // ---- get by id ----
    @Test
    void getByIdReturnsTheInquiry() {
        InquiryEntity entity = new InquiryEntity();
        entity.setId(INQUIRY_ID);
        entity.setRentalUnitId(UNIT_ID);
        entity.setSenderId(SENDER_ID);
        entity.setInquiryStatusId(INITIAL_STATUS_ID);
        entity.setMessage("Is the room still available?");
        entity.setCreatedAt(NOW);
        entity.setUpdatedAt(NOW);
        when(inquiryRepository.findById(INQUIRY_ID)).thenReturn(Optional.of(entity));

        assertThat(service.getInquiryById(INQUIRY_ID)).isEqualTo(new InquiryResponse(
                INQUIRY_ID, UNIT_ID, SENDER_ID, INITIAL_STATUS_ID, "Is the room still available?", NOW, NOW));
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        when(inquiryRepository.findById(INQUIRY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getInquiryById(INQUIRY_ID))
                .isInstanceOf(InquiryNotFoundException.class)
                .hasMessageContaining(INQUIRY_ID.toString());
    }

    // ---- list ----
    private InquiryEntity listedInquiry() {
        InquiryEntity entity = new InquiryEntity();
        entity.setId(INQUIRY_ID);
        entity.setRentalUnitId(UNIT_ID);
        entity.setSenderId(SENDER_ID);
        entity.setInquiryStatusId(INITIAL_STATUS_ID);
        entity.setMessage("Is the room still available?");
        entity.setCreatedAt(NOW);
        entity.setUpdatedAt(NOW);

        return entity;
    }

    @Test
    void listForRentalUnitReturnsAPageNewestFirst() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);
        when(inquiryRepository.findByRentalUnitId(eq(UNIT_ID), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(listedInquiry()), PageRequest.of(0, 20), 1));

        PageResponse<InquiryResponse> page = service.getInquiriesForRentalUnit(UNIT_ID, 0, 20);

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().get(0).id()).isEqualTo(INQUIRY_ID);
        assertThat(page.page()).isEqualTo(0);
        assertThat(page.size()).isEqualTo(20);
        assertThat(page.totalElements()).isEqualTo(1L);
        assertThat(page.totalPages()).isEqualTo(1);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(inquiryRepository).findByRentalUnitId(eq(UNIT_ID), captor.capture());
        assertThat(captor.getValue().getSort().getOrderFor("createdAt").getDirection())
                .isEqualTo(Sort.Direction.DESC);
        assertThat(captor.getValue().getSort().getOrderFor("id")).isNotNull();
    }

    @Test
    void listForRentalUnitReturnsAnEmptyPageWhenThereAreNoInquiries() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);
        when(inquiryRepository.findByRentalUnitId(eq(UNIT_ID), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        PageResponse<InquiryResponse> page = service.getInquiriesForRentalUnit(UNIT_ID, 0, 20);

        assertThat(page.content()).isEmpty();
        assertThat(page.totalElements()).isEqualTo(0L);
    }

    @Test
    void listForRentalUnitThrowsWhenTheUnitDoesNotExist() {
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.getInquiriesForRentalUnit(UNIT_ID, 0, 20))
                .isInstanceOf(InquiryRentalUnitNotFoundException.class);
        verify(inquiryRepository, never()).findByRentalUnitId(any(), any());
    }

    @Test
    void listForSenderReturnsAPageNewestFirst() {
        when(userRepository.existsById(SENDER_ID)).thenReturn(true);
        when(inquiryRepository.findBySenderId(eq(SENDER_ID), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(listedInquiry()), PageRequest.of(0, 20), 1));

        PageResponse<InquiryResponse> page = service.getInquiriesForSender(SENDER_ID, 0, 20);

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().get(0).senderId()).isEqualTo(SENDER_ID);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(inquiryRepository).findBySenderId(eq(SENDER_ID), captor.capture());
        assertThat(captor.getValue().getSort().getOrderFor("createdAt").getDirection())
                .isEqualTo(Sort.Direction.DESC);
    }

    @Test
    void listForSenderThrowsWhenTheUserDoesNotExist() {
        when(userRepository.existsById(SENDER_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.getInquiriesForSender(SENDER_ID, 0, 20))
                .isInstanceOf(InquirySenderNotFoundException.class);
        verify(inquiryRepository, never()).findBySenderId(any(), any());
    }

    @Test
    void listRejectsANegativePageBeforeAnyLookup() {
        assertThatThrownBy(() -> service.getInquiriesForRentalUnit(UNIT_ID, -1, 20))
                .isInstanceOf(InvalidInquiryPageRequestException.class);
        verify(rentalUnitRepository, never()).existsById(any());
    }

    @Test
    void listRejectsASizeOfZero() {
        assertThatThrownBy(() -> service.getInquiriesForRentalUnit(UNIT_ID, 0, 0))
                .isInstanceOf(InvalidInquiryPageRequestException.class);
    }

    @Test
    void listRejectsASizeAboveTheMaximum() {
        assertThatThrownBy(() -> service.getInquiriesForRentalUnit(UNIT_ID, 0, 101))
                .isInstanceOf(InvalidInquiryPageRequestException.class);
    }

    @Test
    void listForSenderRejectsInvalidPaging() {
        assertThatThrownBy(() -> service.getInquiriesForSender(SENDER_ID, 0, 101))
                .isInstanceOf(InvalidInquiryPageRequestException.class);
        verify(userRepository, never()).existsById(any());
    }

    // ---- change status ----
    private InquiryEntity storedInquiry() {
        InquiryEntity entity = new InquiryEntity();
        entity.setId(INQUIRY_ID);
        entity.setRentalUnitId(UNIT_ID);
        entity.setSenderId(SENDER_ID);
        entity.setInquiryStatusId(INITIAL_STATUS_ID);
        entity.setMessage("Is the room still available?");
        entity.setCreatedAt(NOW);
        entity.setUpdatedAt(NOW);

        return entity;
    }

    @Test
    void changeStatusSavesTheNewStatus() {
        InquiryEntity entity = storedInquiry();
        when(inquiryRepository.findById(INQUIRY_ID)).thenReturn(Optional.of(entity));
        when(inquiryStatusRepository.existsById(2L)).thenReturn(true);
        when(inquiryRepository.save(entity)).thenReturn(entity);

        InquiryResponse response = service.changeStatus(INQUIRY_ID, new ChangeInquiryStatusRequest(2L));

        assertThat(response.inquiryStatusId()).isEqualTo(2L);
        assertThat(response.id()).isEqualTo(INQUIRY_ID);
        assertThat(response.rentalUnitId()).isEqualTo(UNIT_ID);
        assertThat(response.senderId()).isEqualTo(SENDER_ID);
        assertThat(response.message()).isEqualTo("Is the room still available?");
        verify(inquiryRepository).save(entity);
    }

    @Test
    void changeStatusToTheCurrentStatusStillSucceeds() {
        InquiryEntity entity = storedInquiry();
        when(inquiryRepository.findById(INQUIRY_ID)).thenReturn(Optional.of(entity));
        when(inquiryStatusRepository.existsById(INITIAL_STATUS_ID)).thenReturn(true);
        when(inquiryRepository.save(entity)).thenReturn(entity);

        InquiryResponse response = service.changeStatus(INQUIRY_ID, new ChangeInquiryStatusRequest(INITIAL_STATUS_ID));

        assertThat(response.inquiryStatusId()).isEqualTo(INITIAL_STATUS_ID);
    }

    @Test
    void changeStatusThrowsWhenTheInquiryDoesNotExist() {
        when(inquiryRepository.findById(INQUIRY_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeStatus(INQUIRY_ID, new ChangeInquiryStatusRequest(2L)))
                .isInstanceOf(InquiryNotFoundException.class)
                .hasMessageContaining(INQUIRY_ID.toString());
        verifyNoInteractions(inquiryStatusRepository);
        verify(inquiryRepository, never()).save(any());
    }

    @Test
    void changeStatusThrowsWhenTheStatusDoesNotExist() {
        when(inquiryRepository.findById(INQUIRY_ID)).thenReturn(Optional.of(storedInquiry()));
        when(inquiryStatusRepository.existsById(99999L)).thenReturn(false);

        assertThatThrownBy(() -> service.changeStatus(INQUIRY_ID, new ChangeInquiryStatusRequest(99999L)))
                .isInstanceOf(InquiryStatusNotFoundException.class)
                .hasMessageContaining("99999");
        verify(inquiryRepository, never()).save(any());
    }
}
