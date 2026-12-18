package propertyrental.platform.listing.domain;

import java.util.UUID;

// This is thrown when the property in the URL does not exist (returned as 404)
public class PropertyFacilityPropertyNotFoundException extends RuntimeException {

    public PropertyFacilityPropertyNotFoundException(UUID propertyId) {
        super("Property with id " + propertyId + " was not found");
    }
}
