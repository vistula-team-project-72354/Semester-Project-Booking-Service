package pl.vistula.booking.api.error;

/**
 * Base for failures where the request is well formed but the current state of
 * the data forbids it; mapped to HTTP 409.
 *
 * <p>Deliberately a dedicated type rather than reusing {@link IllegalStateException}:
 * mapping a broad JDK exception to 409 would quietly report real bugs as a
 * business conflict instead of a 500.
 */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
