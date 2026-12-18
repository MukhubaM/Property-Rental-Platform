package propertyrental.platform.listing.domain;

import java.util.UUID;

public class PropertyInUseException extends RuntimeException {

    public PropertyInUseException(UUID id) {
        super("Property with id " + id + " still has rental units or other records and cannot be deleted");
    }
}
