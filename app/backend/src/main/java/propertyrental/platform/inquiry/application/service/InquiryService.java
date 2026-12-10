package propertyrental.platform.inquiry.application.service;

import java.util.UUID;

import lombok.RequiredArgsConstructor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

@Service
@RequiredArgsConstructor
public class InquiryService {

    // The seeded status every new inquiry starts
    private static final String INITIAL_STATUS_CODE = "NEW";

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
}
