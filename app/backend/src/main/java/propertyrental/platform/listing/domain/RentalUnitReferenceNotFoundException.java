package propertyrental.platform.listing.domain;

// This exception is thrown when the body names a unit type or availability status that does not exist (returned as 400)
public class RentalUnitReferenceNotFoundException extends RuntimeException {

    public RentalUnitReferenceNotFoundException(String field, Object id) {
        super("The " + field + " '" + id + "' does not exist");
    }
}
