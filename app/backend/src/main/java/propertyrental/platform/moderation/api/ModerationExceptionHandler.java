package propertyrental.platform.moderation.api;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import propertyrental.platform.moderation.domain.ReportReasonAlreadyExistsException;
import propertyrental.platform.moderation.domain.ReportReasonInUseException;
import propertyrental.platform.moderation.domain.ReportReasonNotFoundException;
import propertyrental.platform.moderation.domain.ReportStatusNotFoundException;
import propertyrental.platform.moderation.domain.ReportStatusAlreadyExistsException;
import propertyrental.platform.moderation.domain.ReportStatusInUseException;
import propertyrental.platform.moderation.domain.InvalidReportTargetException;
import propertyrental.platform.moderation.domain.ReportPropertyNotFoundException;
import propertyrental.platform.moderation.domain.ReportRentalUnitNotFoundException;
import propertyrental.platform.moderation.domain.ReportReporterInactiveException;
import propertyrental.platform.moderation.domain.ReportReporterNotFoundException;
import propertyrental.platform.moderation.domain.ListingReportNotFoundException;
import propertyrental.platform.moderation.domain.InvalidReportPageRequestException;

@RestControllerAdvice(basePackageClasses = ModerationExceptionHandler.class)
public class ModerationExceptionHandler {

    // 404 (the requested report reason id doesn't exist)
    @ExceptionHandler(ReportReasonNotFoundException.class)
    public ProblemDetail handleReportReasonNotFound(ReportReasonNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Report reason not found");

        return problem;
    }

    // 409 (another report reason already uses this code or name)
    @ExceptionHandler(ReportReasonAlreadyExistsException.class)
    public ProblemDetail handleReportReasonAlreadyExists(ReportReasonAlreadyExistsException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Report reason already exists");

        return problem;
    }

    // 409 (if the report reason is still used by listing reports, so it can't be deleted)
    @ExceptionHandler(ReportReasonInUseException.class)
    public ProblemDetail handleReportReasonInUse(ReportReasonInUseException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Report reason in use");

        return problem;
    }

    // 409 (fallback when the database unique constraint catches a duplicate the service check missed)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "A record with the same unique value already exists");
        problem.setTitle("Duplicate record");

        return problem;
    }

    // 400 (if the request body failed validation (blank or too long fields))
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(error -> errors.put(error.getField(), error.getDefaultMessage()));

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.BAD_REQUEST, "Request validation failed");
        problem.setTitle("Invalid request");
        problem.setProperty("errors", errors);

        return problem;
    }

    // 404 (if the requested report status id doesn't exist)
    @ExceptionHandler(ReportStatusNotFoundException.class)
    public ProblemDetail handleReportStatusNotFound(ReportStatusNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Report status not found");

        return problem;
    }

    // 409 (if another report status already uses this code or name)
    @ExceptionHandler(ReportStatusAlreadyExistsException.class)
    public ProblemDetail handleReportStatusAlreadyExists(ReportStatusAlreadyExistsException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Report status already exists");

        return problem;
    }

    // 409 (if the report status is still used by listing reports, it can't be deleted)
    @ExceptionHandler(ReportStatusInUseException.class)
    public ProblemDetail handleReportStatusInUse(ReportStatusInUseException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Report status in use");

        return problem;
    }

    // 400 (both or neither of propertyId and rentalUnitId were given)
    @ExceptionHandler(InvalidReportTargetException.class)
    public ProblemDetail handleInvalidReportTarget(InvalidReportTargetException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Invalid report target");

        return problem;
    }

    // 404 (the reporter in the body doesn't exist)
    @ExceptionHandler(ReportReporterNotFoundException.class)
    public ProblemDetail handleReportReporterNotFound(ReportReporterNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Reporter not found");

        return problem;
    }

    // 400 (the reporter's account is deactivated)
    @ExceptionHandler(ReportReporterInactiveException.class)
    public ProblemDetail handleReportReporterInactive(ReportReporterInactiveException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Reporter is not active");

        return problem;
    }

    // 404 (the reported property doesn't exist)
    @ExceptionHandler(ReportPropertyNotFoundException.class)
    public ProblemDetail handleReportPropertyNotFound(ReportPropertyNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Property not found");

        return problem;
    }

    // 404 (the reported rental unit doesn't exist)
    @ExceptionHandler(ReportRentalUnitNotFoundException.class)
    public ProblemDetail handleReportRentalUnitNotFound(ReportRentalUnitNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Rental unit not found");

        return problem;
    }

    // 404 (the requested listing report id doesn't exist)
    @ExceptionHandler(ListingReportNotFoundException.class)
    public ProblemDetail handleListingReportNotFound(ListingReportNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Listing report not found");

        return problem;
    }

    // 400 (the page or size parameter is out of range)
    @ExceptionHandler(InvalidReportPageRequestException.class)
    public ProblemDetail handleInvalidReportPageRequest(InvalidReportPageRequestException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Invalid paging parameters");

        return problem;
    }
}