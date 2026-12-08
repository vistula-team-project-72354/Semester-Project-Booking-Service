package pl.vistula.booking.api.error;

/** Thrown when a requested resource does not exist; mapped to HTTP 404. */
public class NotFoundException extends RuntimeException {

    public NotFoundException(String message) {
        super(message);
    }

    public static NotFoundException service(Long id) {
        return new NotFoundException("Service " + id + " does not exist");
    }

    public static NotFoundException booking(Long id) {
        return new NotFoundException("Booking " + id + " does not exist");
    }
}
