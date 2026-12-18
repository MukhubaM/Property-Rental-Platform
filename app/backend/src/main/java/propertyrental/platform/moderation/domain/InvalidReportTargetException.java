package propertyrental.platform.moderation.domain;

// This is thrown when both or neither of propertyId and rentalUnitId are given (returned as 400)
public class InvalidReportTargetException extends RuntimeException {

    public InvalidReportTargetException(String message) {
        super(message);
    }
}
