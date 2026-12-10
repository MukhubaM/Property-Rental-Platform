package propertyrental.platform.inquiry.domain;

import java.util.UUID;

public class InquiryNotFoundException extends RuntimeException {

    public InquiryNotFoundException(UUID id) {
        super("Inquiry with id " + id + " was not found");
    }
}
