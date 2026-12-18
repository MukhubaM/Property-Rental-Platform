package propertyrental.platform.inquiry.domain;

// This exception is thrown when the page or size parameter is out of range (returned as 400)
public class InvalidInquiryPageRequestException extends RuntimeException {

    public InvalidInquiryPageRequestException(String message) {
        super(message);
    }
}
