package pl.vistula.booking.api.error;

import java.time.Instant;
import java.util.List;

/**
 * One response shape for every error the API returns, so a client never has to
 * guess whether a failure is JSON or an HTML error page.
 *
 * @param fields populated only for validation failures; null otherwise
 */
public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String message,
        String path,
        List<FieldProblem> fields) {

    public record FieldProblem(String field, String message) {
    }

    public static ApiError of(int status, String error, String message, String path) {
        return new ApiError(Instant.now(), status, error, message, path, null);
    }
}
