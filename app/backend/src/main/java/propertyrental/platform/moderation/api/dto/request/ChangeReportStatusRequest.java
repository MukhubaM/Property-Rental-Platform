package propertyrental.platform.moderation.api.dto.request;

import jakarta.validation.constraints.NotNull;

// This changes the status of ONE report (Don't confused this with UpdateReportStatusRequest which edits a report status record)
public record ChangeReportStatusRequest(
        @NotNull(message = "reportStatusId must not be null")
        Long reportStatusId
) {}