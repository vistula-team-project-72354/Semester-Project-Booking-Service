package pl.vistula.booking.api;

/**
 * Payload of {@code GET /api/info}.
 *
 * <p>Kept in the same shape as the earlier course assignments, because the
 * endpoint is what a reviewer calls first to identify the application.
 */
public record AppInfo(
        String appName,
        String version,
        String studentId,
        String partnerStudentId,
        String course,
        String description) {
}
