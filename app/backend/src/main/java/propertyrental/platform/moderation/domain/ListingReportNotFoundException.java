package propertyrental.platform.moderation.domain;

import java.util.UUID;

public class ListingReportNotFoundException extends RuntimeException {

    public ListingReportNotFoundException(UUID id) {
        super("Listing report with id " + id + " was not found");
    }
}
