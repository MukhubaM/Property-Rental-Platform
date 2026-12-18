package propertyrental.platform.identity.api;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import propertyrental.platform.identity.domain.RoleAlreadyExistsException;
import propertyrental.platform.identity.domain.RoleNotFoundException;
import propertyrental.platform.identity.domain.RoleInUseException;
import propertyrental.platform.identity.domain.InvalidPageRequestException;
import propertyrental.platform.identity.domain.UserAlreadyExistsException;
import propertyrental.platform.identity.domain.UserNotFoundException;
import propertyrental.platform.identity.domain.UserRoleAlreadyAssignedException;
import propertyrental.platform.identity.domain.UserRoleNotAssignedException;
import propertyrental.platform.identity.domain.ExternalIdentityAlreadyLinkedException;
import propertyrental.platform.identity.domain.ExternalIdentityNotFoundException;

import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice(basePackageClasses = IdentityExceptionHandler.class)
public class IdentityExceptionHandler {

    // 404 (if the requested role id doesn't exist)
    @ExceptionHandler(RoleNotFoundException.class)
    public ProblemDetail handleRoleNotFound(RoleNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Role not found");

        return problem;
    }

    //409 (if another role already uses this code or name)
    @ExceptionHandler(RoleAlreadyExistsException.class)
    public ProblemDetail handleRoleAlreadyExists(RoleAlreadyExistsException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Role already exists");

        return problem;
    }

    //409 (this fallback when the database unique constraint catches a duplicate the service check missed)
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "A role with this code or name already exists");
        problem.setTitle("Role already exists");

        return problem;
    }

    // 400 (when the request body failed validation (blank or too long fields))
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

    // 409 (the role is still assigned to users, so it can't be deleted)
    @ExceptionHandler(RoleInUseException.class)
    public ProblemDetail handleRoleInUse(RoleInUseException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Role in use");

        return problem;
    }

    // 404 (the requested user id doesn't exist)
    @ExceptionHandler(UserNotFoundException.class)
    public ProblemDetail handleUserNotFound(UserNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("User not found");

        return problem;
    }

    // 409 (another user already uses this email)
    @ExceptionHandler(UserAlreadyExistsException.class)
    public ProblemDetail handleUserAlreadyExists(UserAlreadyExistsException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("User already exists");

        return problem;
    }

    // 400 (the page or size parameter is out of range)
    @ExceptionHandler(InvalidPageRequestException.class)
    public ProblemDetail handleInvalidPageRequest(InvalidPageRequestException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
        problem.setTitle("Invalid paging parameters");

        return problem;
    }

    // 409 (the user already has this role)
    @ExceptionHandler(UserRoleAlreadyAssignedException.class)
    public ProblemDetail handleUserRoleAlreadyAssigned(UserRoleAlreadyAssignedException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("Role already assigned");

        return problem;
    }

    // 404 (the user does not have this role)
    @ExceptionHandler(UserRoleNotAssignedException.class)
    public ProblemDetail handleUserRoleNotAssigned(UserRoleNotAssignedException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Role not assigned");

        return problem;
    }

    // 409 (this external identity is already linked to a user)
    @ExceptionHandler(ExternalIdentityAlreadyLinkedException.class)
    public ProblemDetail handleExternalIdentityAlreadyLinked(ExternalIdentityAlreadyLinkedException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, ex.getMessage());
        problem.setTitle("External identity already linked");

        return problem;
    }

    // 404 (if the identity doesn't exist or belongs to another user)
    @ExceptionHandler(ExternalIdentityNotFoundException.class)
    public ProblemDetail handleExternalIdentityNotFound(ExternalIdentityNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("External identity not found");

        return problem;
    }
}