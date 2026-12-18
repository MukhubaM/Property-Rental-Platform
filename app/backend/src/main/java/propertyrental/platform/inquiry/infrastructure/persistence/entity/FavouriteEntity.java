package propertyrental.platform.inquiry.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "favourites")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class FavouriteEntity {

    @EmbeddedId
    private FavouriteId id;

    // This set by the service when the favourite is added
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
