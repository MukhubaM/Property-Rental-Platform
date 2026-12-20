package propertyrental.platform.moderation.application.service;

import jakarta.persistence.criteria.Predicate;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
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
import propertyrental.platform.moderation.domain.ReportStatusNotFoundException;

@Service
@RequiredArgsConstructor
public class ListingReportService {

    // The seeded status every new report starts with (Change it if the seed file uses another code)
    private static final String INITIAL_STATUS_CODE = "OPEN";
    private static final int MAX_PAGE_SIZE = 100;

    private final ListingReportRepository listingReportRepository;
    private final UserRepository userRepository;
    private final PropertyRepository propertyRepository;
    private final RentalUnitRepository rentalUnitRepository;
    private final ReportReasonRepository reportReasonRepository;
    private final ReportStatusRepository reportStatusRepository;
    private final ListingReportMapper listingReportMapper;

    @Transactional
    public ListingReportResponse reportListing(CreateListingReportRequest request) {

        // Exactly one target (400) (This is checked first, before anything is read from the database)
        boolean reportsProperty = request.propertyId() != null;
        boolean reportsRentalUnit = request.rentalUnitId() != null;
        if (reportsProperty == reportsRentalUnit) {
            throw new InvalidReportTargetException(
                    "Exactly one of propertyId and rentalUnitId must be given");
        }

        // 404 if the reporter doesn't exist, 400 if the account is deactivated
        UserEntity reporter = userRepository.findById(request.reporterId())
                .orElseThrow(() -> new ReportReporterNotFoundException(request.reporterId()));
        if (!reporter.isActive()) {
            throw new ReportReporterInactiveException(request.reporterId());
        }

        // 404 if the reported property or rental unit doesn't exist
        if (reportsProperty && !propertyRepository.existsById(request.propertyId())) {
            throw new ReportPropertyNotFoundException(request.propertyId());
        }
        if (reportsRentalUnit && !rentalUnitRepository.existsById(request.rentalUnitId())) {
            throw new ReportRentalUnitNotFoundException(request.rentalUnitId());
        }

        // 404 if the reason doesn't exist
        if (!reportReasonRepository.existsById(request.reasonId())) {
            throw new ReportReasonNotFoundException(request.reasonId());
        }

        // New reports always start with the initial status
        Long statusId = reportStatusRepository.findByCode(INITIAL_STATUS_CODE)
                .map(ReportStatusEntity::getId)
                .orElseThrow(() -> new IllegalStateException(
                        "Report status " + INITIAL_STATUS_CODE + " is missing from the database"));

        ListingReportEntity saved = listingReportRepository.save(
                listingReportMapper.toEntity(request, statusId, request.description().trim()));

        return listingReportMapper.toResponse(saved);
    }

    // This method returns the report or fail with 404 if the id doesn't exist
    @Transactional
    public ListingReportResponse getReportById(UUID id) {

        return listingReportRepository.findById(id)
                .map(listingReportMapper::toResponse)
                .orElseThrow(() -> new ListingReportNotFoundException(id));
    }

    // A page of reports, newest first (Every filter is optional and filters combine with AND)
    @Transactional
    public PageResponse<ListingReportResponse> getReports(int page, int size, Long reportStatusId, Long reasonId,
                                                          UUID propertyId, UUID rentalUnitId, UUID reporterId) {
        if (page < 0) {
            throw new InvalidReportPageRequestException("page must be zero or more");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidReportPageRequestException("size must be between 1 and " + MAX_PAGE_SIZE);
        }

        // Newest first (with the id as a tie-breaker so paging is stable)
        Pageable pageable = PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id")));

        Page<ListingReportEntity> result = listingReportRepository.findAll(
                hasFilters(reportStatusId, reasonId, propertyId, rentalUnitId, reporterId), pageable);

        return PageResponse.from(result.map(listingReportMapper::toResponse));
    }

    // Only the filters that were given become predicates
    private Specification<ListingReportEntity> hasFilters(Long reportStatusId, Long reasonId, UUID propertyId,
                                                          UUID rentalUnitId, UUID reporterId) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (reportStatusId != null) {
                predicates.add(cb.equal(root.get("reportStatusId"), reportStatusId));
            }
            if (reasonId != null) {
                predicates.add(cb.equal(root.get("reasonId"), reasonId));
            }
            if (propertyId != null) {
                predicates.add(cb.equal(root.get("propertyId"), propertyId));
            }
            if (rentalUnitId != null) {
                predicates.add(cb.equal(root.get("rentalUnitId"), rentalUnitId));
            }
            if (reporterId != null) {
                predicates.add(cb.equal(root.get("reporterId"), reporterId));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    @Transactional
    public ListingReportResponse changeStatus(UUID id, ChangeReportStatusRequest request) {

        // 404 if the report doesn't exist
        ListingReportEntity report = listingReportRepository.findById(id)
                .orElseThrow(() -> new ListingReportNotFoundException(id));

        // 404 if the status doesn't exist
        if (!reportStatusRepository.existsById(request.reportStatusId())) {
            throw new ReportStatusNotFoundException(request.reportStatusId());
        }

        // Setting the current value again is fine (idempotent)
        report.setReportStatusId(request.reportStatusId());

        return listingReportMapper.toResponse(listingReportRepository.save(report));
    }
}