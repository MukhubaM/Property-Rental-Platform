package propertyrental.platform.moderation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import propertyrental.platform.identity.infrastructure.persistence.entity.UserEntity;
import propertyrental.platform.identity.infrastructure.persistence.repository.UserRepository;
import propertyrental.platform.listing.infrastructure.persistence.repository.PropertyRepository;
import propertyrental.platform.listing.infrastructure.persistence.repository.RentalUnitRepository;
import propertyrental.platform.moderation.api.dto.request.CreateListingReportRequest;
import propertyrental.platform.moderation.api.dto.response.ListingReportResponse;
import propertyrental.platform.moderation.application.mapper.ListingReportMapper;
import propertyrental.platform.moderation.application.service.ListingReportService;
import propertyrental.platform.moderation.domain.InvalidReportTargetException;
import propertyrental.platform.moderation.domain.ReportPropertyNotFoundException;
import propertyrental.platform.moderation.domain.ReportReasonNotFoundException;
import propertyrental.platform.moderation.domain.ReportRentalUnitNotFoundException;
import propertyrental.platform.moderation.domain.ReportReporterInactiveException;
import propertyrental.platform.moderation.domain.ReportReporterNotFoundException;
import propertyrental.platform.moderation.infrastructure.persistence.entity.ListingReportEntity;
import propertyrental.platform.moderation.infrastructure.persistence.entity.ReportStatusEntity;
import propertyrental.platform.moderation.infrastructure.persistence.repository.ListingReportRepository;
import propertyrental.platform.moderation.infrastructure.persistence.repository.ReportReasonRepository;
import propertyrental.platform.moderation.infrastructure.persistence.repository.ReportStatusRepository;
import propertyrental.platform.moderation.domain.ListingReportNotFoundException;

class ListingReportServiceTest {

    private static final UUID REPORTER_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID PROPERTY_ID = UUID.fromString("22222222-2222-2222-2222-222222222222");
    private static final UUID UNIT_ID = UUID.fromString("33333333-3333-3333-3333-333333333333");
    private static final UUID REPORT_ID = UUID.fromString("44444444-4444-4444-4444-444444444444");
    private static final Long REASON_ID = 2L;
    private static final Long OPEN_STATUS_ID = 1L;
    // Keep in sync with INITIAL_STATUS_CODE in ListingReportService
    private static final String INITIAL_STATUS_CODE = "OPEN";
    private static final Instant NOW = Instant.parse("2026-11-27T08:00:00Z");

    private final ListingReportRepository listingReportRepository = mock(ListingReportRepository.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final PropertyRepository propertyRepository = mock(PropertyRepository.class);
    private final RentalUnitRepository rentalUnitRepository = mock(RentalUnitRepository.class);
    private final ReportReasonRepository reportReasonRepository = mock(ReportReasonRepository.class);
    private final ReportStatusRepository reportStatusRepository = mock(ReportStatusRepository.class);
    private final ListingReportService service = new ListingReportService(
            listingReportRepository, userRepository, propertyRepository, rentalUnitRepository,
            reportReasonRepository, reportStatusRepository, new ListingReportMapper());

    private UserEntity reporter(boolean active) {
        UserEntity user = new UserEntity();
        user.setId(REPORTER_ID);
        user.setActive(active);

        return user;
    }

    private CreateListingReportRequest propertyReport(String description) {

        return new CreateListingReportRequest(REPORTER_ID, PROPERTY_ID, null, REASON_ID, description);
    }

    private CreateListingReportRequest unitReport(String description) {

        return new CreateListingReportRequest(REPORTER_ID, null, UNIT_ID, REASON_ID, description);
    }

    // An active reporter, an existing reason, the initial status and a save that assigns an id and timestamps
    private void reporterReasonAndStatusExist() {
        ReportStatusEntity open = new ReportStatusEntity();
        open.setId(OPEN_STATUS_ID);
        open.setCode(INITIAL_STATUS_CODE);
        open.setName("Open");

        when(userRepository.findById(REPORTER_ID)).thenReturn(Optional.of(reporter(true)));
        when(reportReasonRepository.existsById(REASON_ID)).thenReturn(true);
        when(reportStatusRepository.findByCode(INITIAL_STATUS_CODE)).thenReturn(Optional.of(open));
        when(listingReportRepository.save(any(ListingReportEntity.class))).thenAnswer(invocation -> {
            ListingReportEntity saved = invocation.getArgument(0);
            saved.setId(REPORT_ID);
            saved.setCreatedAt(NOW);
            saved.setUpdatedAt(NOW);

            return saved;
        });
    }

    // ---- success ----
    @Test
    void reportAPropertySavesItWithTheInitialStatus() {
        reporterReasonAndStatusExist();
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(true);

        ListingReportResponse response = service.reportListing(propertyReport("Looks like a scam"));

        assertThat(response).isEqualTo(new ListingReportResponse(REPORT_ID, REPORTER_ID, PROPERTY_ID, null,
                REASON_ID, OPEN_STATUS_ID, "Looks like a scam", NOW, NOW));
        verifyNoInteractions(rentalUnitRepository);
    }

    @Test
    void reportARentalUnitSavesItWithTheInitialStatus() {
        reporterReasonAndStatusExist();
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(true);

        ListingReportResponse response = service.reportListing(unitReport("Wrong photos"));

        assertThat(response).isEqualTo(new ListingReportResponse(REPORT_ID, REPORTER_ID, null, UNIT_ID,
                REASON_ID, OPEN_STATUS_ID, "Wrong photos", NOW, NOW));
        verifyNoInteractions(propertyRepository);
    }

    @Test
    void reportStoresTheDescriptionTrimmed() {
        reporterReasonAndStatusExist();
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(true);

        service.reportListing(propertyReport("  Looks like a scam  "));

        ArgumentCaptor<ListingReportEntity> captor = ArgumentCaptor.forClass(ListingReportEntity.class);
        verify(listingReportRepository).save(captor.capture());
        assertThat(captor.getValue().getDescription()).isEqualTo("Looks like a scam");
        assertThat(captor.getValue().getReporterId()).isEqualTo(REPORTER_ID);
        assertThat(captor.getValue().getReasonId()).isEqualTo(REASON_ID);
    }

    // ---- the one-target rule ----
    @Test
    void reportThrowsWhenNeitherTargetIsGiven() {
        CreateListingReportRequest request =
                new CreateListingReportRequest(REPORTER_ID, null, null, REASON_ID, "Something is wrong");

        assertThatThrownBy(() -> service.reportListing(request))
                .isInstanceOf(InvalidReportTargetException.class);
        verifyNoInteractions(userRepository);
        verify(listingReportRepository, never()).save(any());
    }

    @Test
    void reportThrowsWhenBothTargetsAreGiven() {
        CreateListingReportRequest request =
                new CreateListingReportRequest(REPORTER_ID, PROPERTY_ID, UNIT_ID, REASON_ID, "Something is wrong");

        assertThatThrownBy(() -> service.reportListing(request))
                .isInstanceOf(InvalidReportTargetException.class);
        verifyNoInteractions(userRepository);
        verify(listingReportRepository, never()).save(any());
    }

    // ---- missing references ----
    @Test
    void reportThrowsWhenTheReporterDoesNotExist() {
        when(userRepository.findById(REPORTER_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reportListing(propertyReport("Something is wrong")))
                .isInstanceOf(ReportReporterNotFoundException.class)
                .hasMessageContaining(REPORTER_ID.toString());
        verify(listingReportRepository, never()).save(any());
    }

    @Test
    void reportThrowsWhenTheReporterIsNotActive() {
        when(userRepository.findById(REPORTER_ID)).thenReturn(Optional.of(reporter(false)));

        assertThatThrownBy(() -> service.reportListing(propertyReport("Something is wrong")))
                .isInstanceOf(ReportReporterInactiveException.class);
        verify(listingReportRepository, never()).save(any());
    }

    @Test
    void reportThrowsWhenThePropertyDoesNotExist() {
        when(userRepository.findById(REPORTER_ID)).thenReturn(Optional.of(reporter(true)));
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.reportListing(propertyReport("Something is wrong")))
                .isInstanceOf(ReportPropertyNotFoundException.class)
                .hasMessageContaining(PROPERTY_ID.toString());
        verify(listingReportRepository, never()).save(any());
    }

    @Test
    void reportThrowsWhenTheRentalUnitDoesNotExist() {
        when(userRepository.findById(REPORTER_ID)).thenReturn(Optional.of(reporter(true)));
        when(rentalUnitRepository.existsById(UNIT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.reportListing(unitReport("Something is wrong")))
                .isInstanceOf(ReportRentalUnitNotFoundException.class)
                .hasMessageContaining(UNIT_ID.toString());
        verify(listingReportRepository, never()).save(any());
    }

    @Test
    void reportThrowsWhenTheReasonDoesNotExist() {
        when(userRepository.findById(REPORTER_ID)).thenReturn(Optional.of(reporter(true)));
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(true);
        when(reportReasonRepository.existsById(REASON_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.reportListing(propertyReport("Something is wrong")))
                .isInstanceOf(ReportReasonNotFoundException.class);
        verify(listingReportRepository, never()).save(any());
    }

    @Test
    void reportThrowsWhenTheInitialStatusIsMissing() {
        when(userRepository.findById(REPORTER_ID)).thenReturn(Optional.of(reporter(true)));
        when(propertyRepository.existsById(PROPERTY_ID)).thenReturn(true);
        when(reportReasonRepository.existsById(REASON_ID)).thenReturn(true);
        when(reportStatusRepository.findByCode(INITIAL_STATUS_CODE)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.reportListing(propertyReport("Something is wrong")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(INITIAL_STATUS_CODE);
        verify(listingReportRepository, never()).save(any());
    }

    // ---- get by id ----
    @Test
    void getByIdReturnsTheReport() {
        ListingReportEntity entity = new ListingReportEntity();
        entity.setId(REPORT_ID);
        entity.setReporterId(REPORTER_ID);
        entity.setPropertyId(PROPERTY_ID);
        entity.setReasonId(REASON_ID);
        entity.setReportStatusId(OPEN_STATUS_ID);
        entity.setDescription("Looks like a scam");
        entity.setCreatedAt(NOW);
        entity.setUpdatedAt(NOW);
        when(listingReportRepository.findById(REPORT_ID)).thenReturn(Optional.of(entity));

        assertThat(service.getReportById(REPORT_ID)).isEqualTo(new ListingReportResponse(
                REPORT_ID, REPORTER_ID, PROPERTY_ID, null, REASON_ID, OPEN_STATUS_ID,
                "Looks like a scam", NOW, NOW));
    }

    @Test
    void getByIdThrowsWhenNotFound() {
        when(listingReportRepository.findById(REPORT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getReportById(REPORT_ID))
                .isInstanceOf(ListingReportNotFoundException.class)
                .hasMessageContaining(REPORT_ID.toString());
    }
}
