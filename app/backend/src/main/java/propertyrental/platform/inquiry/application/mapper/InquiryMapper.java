package propertyrental.platform.inquiry.application.mapper;

import java.util.UUID;

import org.springframework.stereotype.Component;

import propertyrental.platform.inquiry.api.dto.response.InquiryResponse;
import propertyrental.platform.inquiry.infrastructure.persistence.entity.InquiryEntity;

@Component
public class InquiryMapper {

    // The service passes in the unit from the URL, the sender, the initial status and the cleaned message
    public InquiryEntity toEntity(UUID rentalUnitId, UUID senderId, Long inquiryStatusId, String message) {
        InquiryEntity inquiry = new InquiryEntity();
        inquiry.setRentalUnitId(rentalUnitId);
        inquiry.setSenderId(senderId);
        inquiry.setInquiryStatusId(inquiryStatusId);
        inquiry.setMessage(message);

        return inquiry;
    }

    public InquiryResponse toResponse(InquiryEntity inquiry) {

        return new InquiryResponse(
                inquiry.getId(),
                inquiry.getRentalUnitId(),
                inquiry.getSenderId(),
                inquiry.getInquiryStatusId(),
                inquiry.getMessage(),
                inquiry.getCreatedAt(),
                inquiry.getUpdatedAt());
    }
}
