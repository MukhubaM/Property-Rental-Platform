package propertyrental.platform.moderation.api.controller;

import java.util.UUID;

import jakarta.validation.Valid;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PatchMapping;

import propertyrental.platform.moderation.api.dto.request.CreateListingReportRequest;
import propertyrental.platform.moderation.api.dto.response.ListingReportResponse;
import propertyrental.platform.moderation.application.service.ListingReportService;
import propertyrental.platform.shared.PageResponse;
import propertyrental.platform.moderation.api.dto.request.ChangeReportStatusRequest;

@RestController
@RequestMapping("/api/v1/listing-reports")
@RequiredArgsConstructor
public class ListingReportController {

    private final ListingReportService listingReportService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ListingReportResponse reportListing(@Valid @RequestBody CreateListingReportRequest request) {

        return listingReportService.reportListing(request);
    }

    @GetMapping("/{id}")
    public ListingReportResponse getReport(@PathVariable("id") UUID id) {

        return listingReportService.getReportById(id);
    }

    @GetMapping
    public PageResponse<ListingReportResponse> getReports(
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size,
            @RequestParam(name = "reportStatusId", required = false) Long reportStatusId,
            @RequestParam(name = "reasonId", required = false) Long reasonId,
            @RequestParam(name = "propertyId", required = false) UUID propertyId,
            @RequestParam(name = "rentalUnitId", required = false) UUID rentalUnitId,
            @RequestParam(name = "reporterId", required = false) UUID reporterId) {

        return listingReportService.getReports(page, size, reportStatusId, reasonId,
                propertyId, rentalUnitId, reporterId);
    }

    @PatchMapping("/{id}/status")
    public ListingReportResponse changeReportStatus(@PathVariable("id")
                                                    UUID id,
                                                    @Valid @RequestBody
                                                    ChangeReportStatusRequest request) {

        return listingReportService.changeStatus(id, request);
    }
}