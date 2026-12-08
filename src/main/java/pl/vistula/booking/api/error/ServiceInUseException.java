package pl.vistula.booking.api.error;

/**
 * A service cannot be deleted while bookings still reference it.
 *
 * <p>Deleting it would either break the foreign key or silently erase booking
 * history, so the API refuses and points at deactivation instead.
 */
public class ServiceInUseException extends ConflictException {

    public ServiceInUseException(String message) {
        super(message);
    }
}
