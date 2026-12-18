package propertyrental.platform.inquiry.domain;

import java.util.UUID;

public class FavouriteNotFoundException extends RuntimeException {

    public FavouriteNotFoundException(UUID rentalUnitId) {
        super("Rental unit " + rentalUnitId + " is not one of this user's favourites");
    }
}
