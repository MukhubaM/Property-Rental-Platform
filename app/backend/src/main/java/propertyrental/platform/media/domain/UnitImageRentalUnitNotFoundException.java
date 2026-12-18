package propertyrental.platform.media.domain;

import java.util.UUID;

// This one is thrown when the rental unit in the URL does not exist (returned as 404)
public class UnitImageRentalUnitNotFoundException extends RuntimeException {

    public UnitImageRentalUnitNotFoundException(UUID rentalUnitId) {
        super("Rental unit with id " + rentalUnitId + " was not found");
    }
}