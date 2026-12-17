package propertyrental.platform.listing.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// The composite primary key of property_facilities (one row per (property, facility) pair)
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class PropertyFacilityId implements Serializable {

    @Column(name = "property_id", nullable = false)
    private UUID propertyId;

    @Column(name = "facility_id", nullable = false)
    private Long facilityId;
}
