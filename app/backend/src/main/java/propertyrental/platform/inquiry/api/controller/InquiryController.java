package propertyrental.platform.inquiry.api.controller;

import jakarta.validation.Valid;

import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PatchMapping;

import propertyrental.platform.inquiry.api.dto.request.CreateInquiryRequest;
import propertyrental.platform.inquiry.api.dto.response.InquiryResponse;
import propertyrental.platform.inquiry.application.service.InquiryService;
import propertyrental.platform.shared.PageResponse;
import propertyrental.platform.inquiry.api.dto.request.ChangeInquiryStatusRequest;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class InquiryController {

    private final InquiryService inquiryService;

    @PostMapping("/rental-units/{rentalUnitId}/inquiries")
    @ResponseStatus(HttpStatus.CREATED)
    public InquiryResponse sendInquiry(@PathVariable("rentalUnitId")
                                       UUID rentalUnitId,
                                       @Valid @RequestBody
                                       CreateInquiryRequest request) {

        return inquiryService.sendInquiry(rentalUnitId, request);
    }

    @GetMapping("/inquiries/{id}")
    public InquiryResponse getInquiry(@PathVariable("id") UUID id) {

        return inquiryService.getInquiryById(id);
    }

    @GetMapping("/rental-units/{rentalUnitId}/inquiries")
    public PageResponse<InquiryResponse> getInquiriesForRentalUnit(
            @PathVariable("rentalUnitId") UUID rentalUnitId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {

        return inquiryService.getInquiriesForRentalUnit(rentalUnitId, page, size);
    }

    @GetMapping("/users/{senderId}/inquiries")
    public PageResponse<InquiryResponse> getInquiriesForSender(
            @PathVariable("senderId") UUID senderId,
            @RequestParam(name = "page", defaultValue = "0") int page,
            @RequestParam(name = "size", defaultValue = "20") int size) {

        return inquiryService.getInquiriesForSender(senderId, page, size);
    }

    @PatchMapping("/inquiries/{id}/status")
    public InquiryResponse changeInquiryStatus(@PathVariable("id")
                                               UUID id,
                                               @Valid @RequestBody
                                               ChangeInquiryStatusRequest request) {

        return inquiryService.changeStatus(id, request);
    }
}
