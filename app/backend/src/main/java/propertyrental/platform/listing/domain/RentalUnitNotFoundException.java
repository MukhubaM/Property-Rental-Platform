package propertyrental.platform.listing.domain;

import java.util.UUID;

public class RentalUnitNotFoundException extends RuntimeException {

    public RentalUnitNotFoundException(UUID id) {
        super("Rental unit with id " + id + " was not found");
    }
}
