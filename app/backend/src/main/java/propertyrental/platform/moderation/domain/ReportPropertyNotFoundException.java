package propertyrental.platform.moderation.domain;

import java.util.UUID;

// This is thrown when the reported property does not exist (returned as 404)
public class ReportPropertyNotFoundException extends RuntimeException {

    public ReportPropertyNotFoundException(UUID propertyId) {
        super("Property with id " + propertyId + " was not found");
    }
}
