package propertyrental.platform.listing.infrastructure.persistence.entity;

import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "property_facilities")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PropertyFacilityEntity {

    @EmbeddedId
    private PropertyFacilityId id;
}
