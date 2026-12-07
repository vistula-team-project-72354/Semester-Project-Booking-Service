package pl.vistula.booking.domain;

import java.util.Map;
import java.util.Set;

/**
 * Lifecycle of a booking request.
 *
 * <p>Allowed transitions are declared here, in one place, so that the rule
 * cannot drift between the controller and the service layer.
 */
public enum BookingStatus {

    /** Submitted by a customer, not yet reviewed. Holds the slot. */
    NEW,

    /** Accepted by staff. Holds the slot. */
    CONFIRMED,

    /** Rejected or cancelled. Releases the slot. */
    DECLINED,

    /** The appointment took place. Terminal. */
    DONE;

    private static final Map<BookingStatus, Set<BookingStatus>> ALLOWED = Map.of(
            NEW, Set.of(CONFIRMED, DECLINED),
            CONFIRMED, Set.of(DONE, DECLINED),
            DECLINED, Set.of(),
            DONE, Set.of()
    );

    /** @return true when this status may be changed into {@code target}. */
    public boolean canTransitionTo(BookingStatus target) {
        return ALLOWED.get(this).contains(target);
    }

    /**
     * @return true when a booking in this status occupies its time slot, so no
     *         other booking of the same service may overlap it.
     */
    public boolean occupiesSlot() {
        return this == NEW || this == CONFIRMED;
    }
}
