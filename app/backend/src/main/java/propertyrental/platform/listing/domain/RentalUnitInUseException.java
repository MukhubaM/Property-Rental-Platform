package propertyrental.platform.listing.domain;

import java.util.UUID;

public class RentalUnitInUseException extends RuntimeException {

    public RentalUnitInUseException(UUID id) {
        super("Rental unit with id " + id + " is still referenced by other records and cannot be deleted");
    }
}