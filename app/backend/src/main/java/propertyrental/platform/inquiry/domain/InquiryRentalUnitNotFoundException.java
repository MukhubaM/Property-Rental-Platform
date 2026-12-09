package propertyrental.platform.inquiry.domain;

import java.util.UUID;

// This exception is thrown when the rental unit in the URL does not exist (returned as 404)
public class InquiryRentalUnitNotFoundException extends RuntimeException {

    public InquiryRentalUnitNotFoundException(UUID rentalUnitId) {
        super("Rental unit with id " + rentalUnitId + " was not found");
    }
}
