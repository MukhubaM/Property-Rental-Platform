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

import propertyrental.platform.moderation.api.dto.request.CreateListingReportRequest;
import propertyrental.platform.moderation.api.dto.response.ListingReportResponse;
import propertyrental.platform.moderation.application.service.ListingReportService;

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
}