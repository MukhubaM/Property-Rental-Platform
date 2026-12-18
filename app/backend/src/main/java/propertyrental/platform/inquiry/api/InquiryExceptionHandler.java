package propertyrental.platform.inquiry.api;

import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.MethodArgumentNotValidException;

import propertyrental.platform.inquiry.domain.InquiryStatusNotFoundException;
import propertyrental.platform.inquiry.domain.InquiryStatusAlreadyExistsException;
import propertyrental.platform.inquiry.domain.InquiryStatusInUseException;
import propertyrental.platform.inquiry.domain.InquiryRentalUnitNotFoundException;
import propertyrental.platform.inquiry.domain.InquirySenderInactiveException;
import propertyrental.platform.inquiry.domain.InquirySenderNotFoundException;
import propertyrental.platform.inquiry.domain.InquiryNotFoundException;
import propertyrental.platform.inquiry.domain.InvalidInquiryPageRequestException;
import propertyrental.platform.inquiry.domain.FavouriteAlreadyExistsException;
import propertyrental.platform.inquiry.domain.FavouriteNotFoundException;
import propertyrental.platform.inquiry.domain.FavouriteRentalUnitNotFoundException;
import propertyrental.platform.inquiry.domain.FavouriteUserNotFoundException;

@RestControllerAdvice(basePackageClasses = InquiryExceptionHandler.class)
public class InquiryExceptionHandler {

    // 404 (if the requested inquiry status id doesn't exist)
    @ExceptionHandler(InquiryStatusNotFoundException.class)
    public ProblemDetail handleNotFound(InquiryStatusNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Inquiry status not found");

        return problem;
    }

    // 409 (if another inquiry status already uses this code or name)
    @ExceptionHandler(InquiryStatusAlreadyExistsException.class)
    public ProblemDetail handleAlreadyExists(InquiryStatusAlreadyExistsException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Inquiry status already exists");

        return problem;
    }

    // 409 (this fallback when the database unique constraint catches a duplicate the service check missed)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "A record with the same unique value already exists");
        problem.setTitle("Duplicate record");

        return problem;
    }

    // 400 (if the request body failed validation [blank or too long fields])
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

    // 409 (if the inquiry status is still used by inquiries, it can't be deleted)
    @ExceptionHandler(InquiryStatusInUseException.class)
    public ProblemDetail handleInquiryStatusInUse(InquiryStatusInUseException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Inquiry status in use");

        return problem;
    }

    // 404 (the rental unit in the URL doesn't exist)
    @ExceptionHandler(InquiryRentalUnitNotFoundException.class)
    public ProblemDetail handleInquiryRentalUnitNotFound(InquiryRentalUnitNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Rental unit not found");

        return problem;
    }

    // 404 (the sender in the body doesn't exist)
    @ExceptionHandler(InquirySenderNotFoundException.class)
    public ProblemDetail handleInquirySenderNotFound(InquirySenderNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Sender not found");

        return problem;
    }

    // 400 (the sender's account is deactivated)
    @ExceptionHandler(InquirySenderInactiveException.class)
    public ProblemDetail handleInquirySenderInactive(InquirySenderInactiveException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Sender is not active");

        return problem;
    }

    // 404 (the requested inquiry id doesn't exist)
    @ExceptionHandler(InquiryNotFoundException.class)
    public ProblemDetail handleInquiryNotFound(InquiryNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Inquiry not found");

        return problem;
    }

    // 400 (the page or size parameter is out of range)
    @ExceptionHandler(InvalidInquiryPageRequestException.class)
    public ProblemDetail handleInvalidInquiryPageRequest(InvalidInquiryPageRequestException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Invalid paging parameters");

        return problem;
    }

    // 404 (the user in the URL doesn't exist)
    @ExceptionHandler(FavouriteUserNotFoundException.class)
    public ProblemDetail handleFavouriteUserNotFound(FavouriteUserNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("User not found");

        return problem;
    }

    // 404 (the rental unit in the body doesn't exist)
    @ExceptionHandler(FavouriteRentalUnitNotFoundException.class)
    public ProblemDetail handleFavouriteRentalUnitNotFound(FavouriteRentalUnitNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Rental unit not found");

        return problem;
    }

    // 409 (the rental unit is already one of the user's favourites)
    @ExceptionHandler(FavouriteAlreadyExistsException.class)
    public ProblemDetail handleFavouriteAlreadyExists(FavouriteAlreadyExistsException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Already a favourite");

        return problem;
    }

    // 404 (the rental unit is not one of the user's favourites)
    @ExceptionHandler(FavouriteNotFoundException.class)
    public ProblemDetail handleFavouriteNotFound(FavouriteNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Favourite not found");

        return problem;
    }
}