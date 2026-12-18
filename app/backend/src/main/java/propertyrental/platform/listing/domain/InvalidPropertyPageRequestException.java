package propertyrental.platform.listing.domain;

// This exception is thrown when the page or size parameter is out of range (returned as 400)
public class InvalidPropertyPageRequestException extends RuntimeException {

    public InvalidPropertyPageRequestException(String message) {
        super(message);
    }
}