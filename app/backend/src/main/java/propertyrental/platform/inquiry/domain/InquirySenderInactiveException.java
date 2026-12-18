package propertyrental.platform.inquiry.domain;

import java.util.UUID;

// This is thrown when the sender's account is deactivated (returned as 400)
public class InquirySenderInactiveException extends RuntimeException {

    public InquirySenderInactiveException(UUID senderId) {
        super("Sender with id " + senderId + " is not an active user");
    }
}
