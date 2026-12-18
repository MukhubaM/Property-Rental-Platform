package propertyrental.platform.moderation.application.mapper;

import org.springframework.stereotype.Component;

import propertyrental.platform.moderation.api.dto.request.CreateListingReportRequest;
import propertyrental.platform.moderation.api.dto.response.ListingReportResponse;
import propertyrental.platform.moderation.infrastructure.persistence.entity.ListingReportEntity;

@Component
public class ListingReportMapper {

    // The service passes in the initial status and the cleaned description
    public ListingReportEntity toEntity(CreateListingReportRequest request, Long reportStatusId, String description) {
        ListingReportEntity report = new ListingReportEntity();
        report.setReporterId(request.reporterId());
        report.setPropertyId(request.propertyId());
        report.setRentalUnitId(request.rentalUnitId());
        report.setReasonId(request.reasonId());
        report.setReportStatusId(reportStatusId);
        report.setDescription(description);

        return report;
    }

    public ListingReportResponse toResponse(ListingReportEntity report) {

        return new ListingReportResponse(
                report.getId(),
                report.getReporterId(),
                report.getPropertyId(),
                report.getRentalUnitId(),
                report.getReasonId(),
                report.getReportStatusId(),
                report.getDescription(),
                report.getCreatedAt(),
                report.getUpdatedAt());
    }
}
