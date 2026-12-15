package propertyrental.platform.inquiry.api.dto.request;

import jakarta.validation.constraints.NotNull;

// This changes the status of ONE inquiry (Not to be confused with UpdateInquiryStatusRequest, which edits an inquiry status record)
public record ChangeInquiryStatusRequest(
        @NotNull(message = "inquiryStatusId must not be null")
        Long inquiryStatusId
) {}
