package propertyrental.platform.moderation.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

@Entity
@Table(name = "listing_reports")
@Getter
@Setter
@NoArgsConstructor
public class ListingReportEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    // Plain id columns instead of entity links (the service checks that each reference exists)
    // The reporter and the target can never change once the report is filed
    @Column(name = "reporter_id", nullable = false, updatable = false)
    private UUID reporterId;

    // Exactly one of these two is set
    @Column(name = "property_id", updatable = false)
    private UUID propertyId;

    @Column(name = "rental_unit_id", updatable = false)
    private UUID rentalUnitId;

    @Column(name = "reason_id", nullable = false)
    private Long reasonId;

    @Column(name = "report_status_id", nullable = false)
    private Long reportStatusId;

    // This set the length to match the migration
    @Column(name = "description", nullable = false, length = 2000)
    private String description;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;
}
