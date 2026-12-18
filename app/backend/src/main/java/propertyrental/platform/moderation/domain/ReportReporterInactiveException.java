package propertyrental.platform.moderation.domain;

import java.util.UUID;

// This exception is thrown when the reporter's account is deactivated (returned as 400)
public class ReportReporterInactiveException extends RuntimeException {

    public ReportReporterInactiveException(UUID reporterId) {
        super("Reporter with id " + reporterId + " is not an active user");
    }
}
