package propertyrental.platform.inquiry.domain;

import java.util.UUID;

public class FavouriteAlreadyExistsException extends RuntimeException {

    public FavouriteAlreadyExistsException(UUID rentalUnitId) {
        super("Rental unit " + rentalUnitId + " is already one of this user's favourites");
    }
}
