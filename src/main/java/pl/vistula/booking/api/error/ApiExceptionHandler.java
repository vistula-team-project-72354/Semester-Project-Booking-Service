package pl.vistula.booking.api.error;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import pl.vistula.booking.domain.InvalidStatusTransitionException;

/**
 * Turns exceptions into {@link ApiError} responses.
 *
 * <p>Scoped to the {@code api} package on purpose: a repository-wide advice also
 * intercepts failures from static resource handling and any future UI, which
 * makes the API error contract accidental rather than declared.
 *
 * <p>The price of that scope: errors the DispatcherServlet raises BEFORE it
 * picks a controller - an unmapped path, or a method the endpoint does not
 * support - never reach this class, so those responses keep the container
 * default and carry no ApiError body. Only the status code is part of the
 * contract there.
 */
@RestControllerAdvice(basePackages = "pl.vistula.booking.api")
public class ApiExceptionHandler {

    /** Bean Validation failures on a request body: report every bad field at once. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> onValidationFailure(MethodArgumentNotValidException exception,
                                                        HttpServletRequest request) {
        List<ApiError.FieldProblem> fields = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new ApiError.FieldProblem(error.getField(), error.getDefaultMessage()))
                .toList();
        ApiError body = new ApiError(
                Instant.now(),
                HttpStatus.BAD_REQUEST.value(),
                "Bad Request",
                "Request body failed validation",
                request.getRequestURI(),
                fields);
        return ResponseEntity.badRequest().body(body);
    }

    /** Malformed JSON, or a value that does not fit its type - an unknown status, for example. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> onUnreadableBody(HttpServletRequest request) {
        return ResponseEntity.badRequest().body(ApiError.of(
                HttpStatus.BAD_REQUEST.value(),
                "Bad Request",
                "Request body is missing or not valid JSON for this endpoint",
                request.getRequestURI()));
    }

    /** A path variable of the wrong type, for example /api/bookings/abc. */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> onTypeMismatch(MethodArgumentTypeMismatchException exception,
                                                   HttpServletRequest request) {
        return ResponseEntity.badRequest().body(ApiError.of(
                HttpStatus.BAD_REQUEST.value(),
                "Bad Request",
                "Parameter '" + exception.getName() + "' has an invalid value",
                request.getRequestURI()));
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiError> onNotFound(NotFoundException exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(ApiError.of(
                HttpStatus.NOT_FOUND.value(), "Not Found", exception.getMessage(), request.getRequestURI()));
    }

    /** Any state-based refusal: a taken slot, or a service that still has bookings. */
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiError> onConflict(ConflictException exception, HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiError.of(
                HttpStatus.CONFLICT.value(), "Conflict", exception.getMessage(), request.getRequestURI()));
    }

    /** Raised by Booking.changeStatusTo for a transition the lifecycle forbids. */
    @ExceptionHandler(InvalidStatusTransitionException.class)
    public ResponseEntity<ApiError> onInvalidTransition(InvalidStatusTransitionException exception,
                                                        HttpServletRequest request) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(ApiError.of(
                HttpStatus.CONFLICT.value(), "Conflict", exception.getMessage(), request.getRequestURI()));
    }
}
