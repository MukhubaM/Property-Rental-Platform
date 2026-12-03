package propertyrental.platform.listing.domain;

import java.util.UUID;

// This one is thrown when the property in the URL does not exist (returned as 404)
public class RentalUnitPropertyNotFoundException extends RuntimeException {

    public RentalUnitPropertyNotFoundException(UUID propertyId) {
        super("Property with id " + propertyId + " was not found");
    }
}