package propertyrental.platform.moderation.domain;

// This is thrown when the page or size parameter is out of range (returned as 400)
public class InvalidReportPageRequestException extends RuntimeException {

    public InvalidReportPageRequestException(String message) {
        super(message);
    }
}