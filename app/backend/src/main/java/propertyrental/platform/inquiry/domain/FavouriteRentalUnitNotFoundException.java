package propertyrental.platform.inquiry.domain;

import java.util.UUID;

// This is thrown when the rental unit in the body does not exist (returned as 404)
public class FavouriteRentalUnitNotFoundException extends RuntimeException {

    public FavouriteRentalUnitNotFoundException(UUID rentalUnitId) {
        super("Rental unit with id " + rentalUnitId + " was not found");
    }
}
