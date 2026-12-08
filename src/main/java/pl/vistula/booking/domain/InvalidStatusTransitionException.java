package pl.vistula.booking.domain;

/**
 * A status change that the booking lifecycle does not allow.
 *
 * <p>Lives in the domain package because the rule it guards is a domain rule;
 * the web layer decides that it means HTTP 409.
 */
public class InvalidStatusTransitionException extends RuntimeException {

    public InvalidStatusTransitionException(BookingStatus from, BookingStatus to) {
        super("Cannot change booking status from " + from + " to " + to);
    }
}
