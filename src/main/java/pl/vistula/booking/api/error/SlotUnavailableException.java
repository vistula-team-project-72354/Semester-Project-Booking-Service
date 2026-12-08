package pl.vistula.booking.api.error;

/**
 * The requested time overlaps a booking that already holds the slot.
 *
 * <p>409 rather than 400: the request is valid, it just lost a race for a slot
 * that is already taken.
 */
public class SlotUnavailableException extends ConflictException {

    public SlotUnavailableException(String message) {
        super(message);
    }
}
