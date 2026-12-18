package propertyrental.platform.inquiry.domain;

import java.util.UUID;

// This exception is thrown when the sender in the body does not exist (returned as 404)
public class InquirySenderNotFoundException extends RuntimeException {

    public InquirySenderNotFoundException(UUID senderId) {
        super("Sender with id " + senderId + " was not found");
    }
}
