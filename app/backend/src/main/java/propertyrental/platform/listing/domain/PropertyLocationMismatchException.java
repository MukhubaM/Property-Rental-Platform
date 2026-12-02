package propertyrental.platform.listing.domain;

// This exception is thrown when the city is not in the province or the suburb is not in the city (returned as 400)
public class PropertyLocationMismatchException extends RuntimeException {

    public PropertyLocationMismatchException(String message) {
        super(message);
    }
}
