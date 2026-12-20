package propertyrental.platform.moderation.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;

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
import propertyrental.platform.moderation.domain.InvalidReportPageRequestException;
import propertyrental.platform.shared.PageResponse;
import propertyrental.platform.moderation.api.dto.request.ChangeReportStatusRequest;
import propertyrental.platform.moderation.domain.ListingReportNotFoundException;
import propertyrental.platform.moderation.domain.ReportStatusNotFoundException;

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

    // ---- list (shared fixtures) ----
    @SuppressWarnings("unchecked")
    private final Root<ListingReportEntity> root = mock(Root.class);
    private final CriteriaQuery<?> criteriaQuery = mock(CriteriaQuery.class);
    private final CriteriaBuilder criteriaBuilder = mock(CriteriaBuilder.class);
    private final Map<String, Path<Object>> paths = new HashMap<>();

    // This stand-ins for the JPA criteria objects so that the filters can be checked without a database
    @SuppressWarnings({"unchecked", "rawtypes"})
    private void prepareCriteria() {
        for (String name : List.of("reportStatusId", "reasonId", "propertyId", "rentalUnitId", "reporterId")) {
            Path<Object> path = mock(Path.class);
            paths.put(name, path);
            doReturn(path).when(root).get(name);
        }
        when(criteriaBuilder.equal(any(Expression.class), any(Object.class))).thenReturn(mock(Predicate.class));
    }

    private ListingReportEntity listedReport() {
        ListingReportEntity entity = new ListingReportEntity();
        entity.setId(REPORT_ID);
        entity.setReporterId(REPORTER_ID);
        entity.setPropertyId(PROPERTY_ID);
        entity.setReasonId(REASON_ID);
        entity.setReportStatusId(OPEN_STATUS_ID);
        entity.setDescription("Looks like a scam");
        entity.setCreatedAt(NOW);
        entity.setUpdatedAt(NOW);

        return entity;
    }

    private void repositoryReturnsOneReport() {
        when(listingReportRepository.findAll(ArgumentMatchers.<Specification<ListingReportEntity>>any(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(listedReport()), PageRequest.of(0, 20), 1));
    }

    // This runs the specification that the service passed to the repository against the stand-in criteria objects
    private void applyCapturedSpecification() {
        ArgumentCaptor<Specification> captor = ArgumentCaptor.forClass(Specification.class);
        verify(listingReportRepository).findAll(captor.capture(), any(Pageable.class));
        captor.getValue().toPredicate(root, criteriaQuery, criteriaBuilder);
    }

    private void verifyEqual(String field, Object value) {
        verify(criteriaBuilder).equal(paths.get(field), value);
    }

// ---- list ----
    @Test
    void listReturnsAPageNewestFirst() {
        repositoryReturnsOneReport();

        PageResponse<ListingReportResponse> page = service.getReports(0, 20, null, null, null, null, null);

        assertThat(page.content()).hasSize(1);
        assertThat(page.content().get(0).id()).isEqualTo(REPORT_ID);
        assertThat(page.page()).isEqualTo(0);
        assertThat(page.size()).isEqualTo(20);
        assertThat(page.totalElements()).isEqualTo(1L);
        assertThat(page.totalPages()).isEqualTo(1);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(listingReportRepository)
                .findAll(ArgumentMatchers.<Specification<ListingReportEntity>>any(), captor.capture());
        assertThat(captor.getValue().getSort().getOrderFor("createdAt").getDirection())
                .isEqualTo(Sort.Direction.DESC);
        assertThat(captor.getValue().getSort().getOrderFor("id")).isNotNull();
    }

    @Test
    void listWithNoFiltersAddsNoConditions() {
        prepareCriteria();
        repositoryReturnsOneReport();

        service.getReports(0, 20, null, null, null, null, null);

        applyCapturedSpecification();
        verify(criteriaBuilder, never()).equal(any(Expression.class), any(Object.class));
    }

    @Test
    void listAppliesEveryFilter() {
        prepareCriteria();
        repositoryReturnsOneReport();

        service.getReports(0, 20, 1L, 2L, PROPERTY_ID, UNIT_ID, REPORTER_ID);

        applyCapturedSpecification();
        verifyEqual("reportStatusId", 1L);
        verifyEqual("reasonId", 2L);
        verifyEqual("propertyId", PROPERTY_ID);
        verifyEqual("rentalUnitId", UNIT_ID);
        verifyEqual("reporterId", REPORTER_ID);
    }

    @Test
    void listAppliesOnlyTheFiltersThatWereGiven() {
        prepareCriteria();
        repositoryReturnsOneReport();

        service.getReports(0, 20, null, 2L, null, null, null);

        applyCapturedSpecification();
        verifyEqual("reasonId", 2L);
        verify(criteriaBuilder, times(1)).equal(any(Expression.class), any(Object.class));
    }

    @Test
    void listRejectsANegativePage() {
        assertThatThrownBy(() -> service.getReports(-1, 20, null, null, null, null, null))
                .isInstanceOf(InvalidReportPageRequestException.class);
        verify(listingReportRepository, never())
                .findAll(ArgumentMatchers.<Specification<ListingReportEntity>>any(), any(Pageable.class));
    }

    @Test
    void listRejectsASizeOfZero() {
        assertThatThrownBy(() -> service.getReports(0, 0, null, null, null, null, null))
                .isInstanceOf(InvalidReportPageRequestException.class);
    }

    @Test
    void listRejectsASizeAboveTheMaximum() {
        assertThatThrownBy(() -> service.getReports(0, 101, null, null, null, null, null))
                .isInstanceOf(InvalidReportPageRequestException.class);
    }

    // ---- change status ----
    private ListingReportEntity storedReport() {
        ListingReportEntity entity = new ListingReportEntity();
        entity.setId(REPORT_ID);
        entity.setReporterId(REPORTER_ID);
        entity.setPropertyId(PROPERTY_ID);
        entity.setReasonId(REASON_ID);
        entity.setReportStatusId(OPEN_STATUS_ID);
        entity.setDescription("Looks like a scam");
        entity.setCreatedAt(NOW);
        entity.setUpdatedAt(NOW);

        return entity;
    }

    @Test
    void changeStatusSavesTheNewStatus() {
        ListingReportEntity entity = storedReport();
        when(listingReportRepository.findById(REPORT_ID)).thenReturn(Optional.of(entity));
        when(reportStatusRepository.existsById(2L)).thenReturn(true);
        when(listingReportRepository.save(entity)).thenReturn(entity);

        ListingReportResponse response = service.changeStatus(REPORT_ID, new ChangeReportStatusRequest(2L));

        assertThat(response.reportStatusId()).isEqualTo(2L);
        assertThat(response.id()).isEqualTo(REPORT_ID);
        assertThat(response.reporterId()).isEqualTo(REPORTER_ID);
        assertThat(response.propertyId()).isEqualTo(PROPERTY_ID);
        assertThat(response.description()).isEqualTo("Looks like a scam");
        verify(listingReportRepository).save(entity);
    }

    @Test
    void changeStatusToTheCurrentStatusStillSucceeds() {
        ListingReportEntity entity = storedReport();
        when(listingReportRepository.findById(REPORT_ID)).thenReturn(Optional.of(entity));
        when(reportStatusRepository.existsById(OPEN_STATUS_ID)).thenReturn(true);
        when(listingReportRepository.save(entity)).thenReturn(entity);

        ListingReportResponse response = service.changeStatus(REPORT_ID, new ChangeReportStatusRequest(OPEN_STATUS_ID));

        assertThat(response.reportStatusId()).isEqualTo(OPEN_STATUS_ID);
    }

    @Test
    void changeStatusThrowsWhenTheReportDoesNotExist() {
        when(listingReportRepository.findById(REPORT_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.changeStatus(REPORT_ID, new ChangeReportStatusRequest(2L)))
                .isInstanceOf(ListingReportNotFoundException.class)
                .hasMessageContaining(REPORT_ID.toString());
        verifyNoInteractions(reportStatusRepository);
        verify(listingReportRepository, never()).save(any());
    }

    @Test
    void changeStatusThrowsWhenTheStatusDoesNotExist() {
        when(listingReportRepository.findById(REPORT_ID)).thenReturn(Optional.of(storedReport()));
        when(reportStatusRepository.existsById(99999L)).thenReturn(false);

        assertThatThrownBy(() -> service.changeStatus(REPORT_ID, new ChangeReportStatusRequest(99999L)))
                .isInstanceOf(ReportStatusNotFoundException.class)
                .hasMessageContaining("99999");
        verify(listingReportRepository, never()).save(any());
    }
}
