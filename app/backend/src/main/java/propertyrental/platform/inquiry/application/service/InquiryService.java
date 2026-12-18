package propertyrental.platform.inquiry.application.service;

import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import propertyrental.platform.identity.infrastructure.persistence.entity.UserEntity;
import propertyrental.platform.identity.infrastructure.persistence.repository.UserRepository;
import propertyrental.platform.inquiry.api.dto.request.CreateInquiryRequest;
import propertyrental.platform.inquiry.api.dto.response.InquiryResponse;
import propertyrental.platform.inquiry.application.mapper.InquiryMapper;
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

@Service
@RequiredArgsConstructor
public class InquiryService {

    // The seeded status every new inquiry starts
    private static final String INITIAL_STATUS_CODE = "NEW";
    private static final int MAX_PAGE_SIZE = 100;

    private final InquiryRepository inquiryRepository;
    private final RentalUnitRepository rentalUnitRepository;
    private final UserRepository userRepository;
    private final InquiryStatusRepository inquiryStatusRepository;
    private final InquiryMapper inquiryMapper;

    @Transactional
    public InquiryResponse sendInquiry(UUID rentalUnitId, CreateInquiryRequest request) {

        // 404 if the rental unit doesn't exist
        if (!rentalUnitRepository.existsById(rentalUnitId)) {
            throw new InquiryRentalUnitNotFoundException(rentalUnitId);
        }

        // 404 if the sender doesn't exist, 400 if the account is deactivated
        UserEntity sender = userRepository.findById(request.senderId())
                .orElseThrow(() -> new InquirySenderNotFoundException(request.senderId()));
        if (!sender.isActive()) {
            throw new InquirySenderInactiveException(request.senderId());
        }

        // New inquiries always start with the initial status
        Long statusId = inquiryStatusRepository.findByCode(INITIAL_STATUS_CODE)
                .map(InquiryStatusEntity::getId)
                .orElseThrow(() -> new IllegalStateException(
                        "Inquiry status " + INITIAL_STATUS_CODE + " is missing from the database"));

        InquiryEntity saved = inquiryRepository.save(
                inquiryMapper.toEntity(rentalUnitId, request.senderId(), statusId, request.message().trim()));

        return inquiryMapper.toResponse(saved);
    }

    // This returns the inquiry or fail with 404 if the id doesn't exist
    @Transactional
    public InquiryResponse getInquiryById(UUID id) {

        return inquiryRepository.findById(id)
                .map(inquiryMapper::toResponse)
                .orElseThrow(() -> new InquiryNotFoundException(id));
    }

    // The inquiries received for a rental unit, newest first
    @Transactional(readOnly = true)
    public PageResponse<InquiryResponse> getInquiriesForRentalUnit(UUID rentalUnitId, int page, int size) {
        // Validate the paging first (400), then the unit (404)
        Pageable pageable = pageable(page, size);
        if (!rentalUnitRepository.existsById(rentalUnitId)) {
            throw new InquiryRentalUnitNotFoundException(rentalUnitId);
        }

        return PageResponse.from(
                inquiryRepository.findByRentalUnitId(rentalUnitId, pageable).map(inquiryMapper::toResponse));
    }

    // The inquiries a user has sent (newest first)
    @Transactional
    public PageResponse<InquiryResponse> getInquiriesForSender(UUID senderId, int page, int size) {
        Pageable pageable = pageable(page, size);
        if (!userRepository.existsById(senderId)) {
            throw new InquirySenderNotFoundException(senderId);
        }

        return PageResponse.from(
                inquiryRepository.findBySenderId(senderId, pageable).map(inquiryMapper::toResponse));
    }

    // This validates the paging parameters (Newest first, with the id as a tie-breaker so paging is stable)
    private Pageable pageable(int page, int size) {
        if (page < 0) {
            throw new InvalidInquiryPageRequestException("page must be zero or more");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new InvalidInquiryPageRequestException("size must be between 1 and " + MAX_PAGE_SIZE);
        }

        return PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("id")));
    }

    @Transactional
    public InquiryResponse changeStatus(UUID id, ChangeInquiryStatusRequest request) {

        // 404 if the inquiry doesn't exist
        InquiryEntity inquiry = inquiryRepository.findById(id)
                .orElseThrow(() -> new InquiryNotFoundException(id));

        // 404 if the status doesn't exist
        if (!inquiryStatusRepository.existsById(request.inquiryStatusId())) {
            throw new InquiryStatusNotFoundException(request.inquiryStatusId());
        }

        // Setting the current value again is also fine (idempotent)
        inquiry.setInquiryStatusId(request.inquiryStatusId());

        return inquiryMapper.toResponse(inquiryRepository.save(inquiry));
    }
}
