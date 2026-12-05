package propertyrental.platform.listing.domain;

import java.util.UUID;

public class PropertyNotFoundException extends RuntimeException {

    public PropertyNotFoundException(UUID id) {
        super("Property with id " + id + " was not found");
    }
}