package propertyrental.platform.moderation.domain;

import java.util.UUID;

// This exception is thrown when the reported rental unit does not exist (returned as 404)
public class ReportRentalUnitNotFoundException extends RuntimeException {

    public ReportRentalUnitNotFoundException(UUID rentalUnitId) {
        super("Rental unit with id " + rentalUnitId + " was not found");
    }
}
