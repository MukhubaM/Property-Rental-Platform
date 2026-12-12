package propertyrental.platform.inquiry.infrastructure.persistence.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import propertyrental.platform.inquiry.infrastructure.persistence.entity.InquiryEntity;

@Repository
public interface InquiryRepository extends JpaRepository<InquiryEntity, UUID> {

    // Inquiries received for a rental unit
    Page<InquiryEntity> findByRentalUnitId(UUID rentalUnitId, Pageable pageable);

    // Inquiries sent by a user
    Page<InquiryEntity> findBySenderId(UUID senderId, Pageable pageable);
}