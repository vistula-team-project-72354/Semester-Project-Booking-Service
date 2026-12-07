package pl.vistula.booking.repository;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.vistula.booking.domain.Booking;
import pl.vistula.booking.domain.BookingStatus;

public interface BookingRepository extends JpaRepository<Booking, Long> {

    /**
     * Core business rule: two bookings of the same service may not overlap.
     *
     * <p>Two half-open intervals [a1, a2) and [b1, b2) overlap exactly when
     * {@code a1 < b2 && a2 > b1}. Using half-open intervals is what makes a
     * booking ending at 10:00 and one starting at 10:00 not a conflict.
     *
     * <p>{@code excludedId} lets an existing booking be rescheduled without
     * conflicting with itself; pass a negative value when creating.
     */
    @Query("""
            select count(b) > 0 from Booking b
            where b.serviceOffering.id = :serviceId
              and b.status in :occupying
              and b.id <> :excludedId
              and b.startsAt < :endsAt
              and b.endsAt > :startsAt
            """)
    boolean existsOverlapping(@Param("serviceId") Long serviceId,
                              @Param("startsAt") LocalDateTime startsAt,
                              @Param("endsAt") LocalDateTime endsAt,
                              @Param("occupying") Collection<BookingStatus> occupying,
                              @Param("excludedId") Long excludedId);

    List<Booking> findByStatusOrderByStartsAtAsc(BookingStatus status);

    List<Booking> findAllByOrderByStartsAtAsc();

    List<Booking> findByServiceOfferingIdOrderByStartsAtAsc(Long serviceOfferingId);

    /** Bookings of one service inside a day, used to compute free slots. */
    List<Booking> findByServiceOfferingIdAndStatusInAndStartsAtBetweenOrderByStartsAtAsc(
            Long serviceOfferingId,
            Collection<BookingStatus> statuses,
            LocalDateTime from,
            LocalDateTime to);
}
