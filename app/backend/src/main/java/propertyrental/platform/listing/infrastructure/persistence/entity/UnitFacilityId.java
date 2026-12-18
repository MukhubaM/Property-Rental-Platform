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

// The composite primary key of unit_facilities (one row per (rental unit, facility) pair)
@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class UnitFacilityId implements Serializable {

    @Column(name = "rental_unit_id", nullable = false)
    private UUID rentalUnitId;

    @Column(name = "facility_id", nullable = false)
    private Long facilityId;
}
