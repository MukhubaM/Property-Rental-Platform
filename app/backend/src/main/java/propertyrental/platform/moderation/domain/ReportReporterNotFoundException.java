package propertyrental.platform.moderation.domain;

import java.util.UUID;

// This one is thrown when the reporter in the body does not exist (returned as 404)
public class ReportReporterNotFoundException extends RuntimeException {

    public ReportReporterNotFoundException(UUID reporterId) {
        super("Reporter with id " + reporterId + " was not found");
    }
}