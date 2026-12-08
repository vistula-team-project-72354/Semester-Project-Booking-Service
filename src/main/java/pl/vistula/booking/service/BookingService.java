package pl.vistula.booking.service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.vistula.booking.api.dto.BookingRequest;
import pl.vistula.booking.api.error.ConflictException;
import pl.vistula.booking.api.error.NotFoundException;
import pl.vistula.booking.api.error.SlotUnavailableException;
import pl.vistula.booking.domain.Booking;
import pl.vistula.booking.domain.BookingStatus;
import pl.vistula.booking.domain.ServiceOffering;
import pl.vistula.booking.config.BookingProperties;
import pl.vistula.booking.repository.BookingRepository;

@Service
@Transactional(readOnly = true)
public class BookingService {

    /** Statuses that hold a slot, so nothing else may overlap them. */
    static final Set<BookingStatus> OCCUPYING = Arrays.stream(BookingStatus.values())
            .filter(BookingStatus::occupiesSlot)
            .collect(Collectors.toUnmodifiableSet());

    /** existsOverlapping always excludes one id; nothing can ever have this one. */
    private static final long NO_EXCLUSION = -1L;

    private final BookingRepository bookings;
    private final ServiceCatalog catalog;
    private final BookingProperties properties;

    public BookingService(BookingRepository bookings, ServiceCatalog catalog, BookingProperties properties) {
        this.bookings = bookings;
        this.catalog = catalog;
        this.properties = properties;
    }

    public List<Booking> list(BookingStatus status, Long serviceId) {
        if (status != null) {
            return bookings.findByStatusOrderByStartsAtAsc(status);
        }
        if (serviceId != null) {
            return bookings.findByServiceOfferingIdOrderByStartsAtAsc(serviceId);
        }
        return bookings.findAllByOrderByStartsAtAsc();
    }

    public Booking get(Long id) {
        return bookings.findWithServiceById(id).orElseThrow(() -> NotFoundException.booking(id));
    }

    @Transactional
    public Booking create(BookingRequest request) {
        ServiceOffering offering = catalog.getBookable(request.serviceId());
        LocalDateTime startsAt = request.startsAt();
        LocalDateTime endsAt = startsAt.plusMinutes(offering.getDurationMinutes());

        requireWithinOpeningHours(startsAt, endsAt);

        if (bookings.existsOverlapping(offering.getId(), startsAt, endsAt, OCCUPYING, NO_EXCLUSION)) {
            throw new SlotUnavailableException("Service " + offering.getId()
                    + " is already booked between " + startsAt + " and " + endsAt);
        }

        return bookings.save(new Booking(
                offering,
                request.customerName(),
                request.customerPhone(),
                request.customerEmail(),
                startsAt,
                request.note()));
    }

    /**
     * Opening hours are enforced on writes too, not only when listing free
     * slots. Checking them only in the availability endpoint would let a direct
     * POST book 03:00, and the two halves of the API would disagree.
     */
    private void requireWithinOpeningHours(LocalDateTime startsAt, LocalDateTime endsAt) {
        boolean startsTooEarly = startsAt.toLocalTime().isBefore(properties.opensAt());
        boolean endsTooLate = endsAt.toLocalDate().isAfter(startsAt.toLocalDate())
                || endsAt.toLocalTime().isAfter(properties.closesAt());
        if (startsTooEarly || endsTooLate) {
            throw new ConflictException("A booking must start at or after " + properties.opensAt()
                    + " and end by " + properties.closesAt() + " on the same day");
        }
    }

    @Transactional
    public Booking changeStatus(Long id, BookingStatus target) {
        Booking booking = get(id);
        booking.changeStatusTo(target);
        return bookings.save(booking);
    }

    @Transactional
    public void delete(Long id) {
        bookings.delete(get(id));
    }
}
