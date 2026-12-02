package propertyrental.platform.identity.domain;

// This exception is thrown when the page or size parameter is out of range (returned as 400)
public class InvalidPageRequestException extends RuntimeException {

    public InvalidPageRequestException(String message) {
        super(message);
    }
}