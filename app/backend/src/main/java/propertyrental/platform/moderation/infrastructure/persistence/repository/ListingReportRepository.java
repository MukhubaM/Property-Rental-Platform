package propertyrental.platform.moderation.infrastructure.persistence.repository;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import propertyrental.platform.moderation.infrastructure.persistence.entity.ListingReportEntity;

@Repository
public interface ListingReportRepository extends JpaRepository<ListingReportEntity, UUID>, JpaSpecificationExecutor<ListingReportEntity> {
}
