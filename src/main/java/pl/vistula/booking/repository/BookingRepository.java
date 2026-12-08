package pl.vistula.booking.repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import pl.vistula.booking.domain.Booking;
import pl.vistula.booking.domain.BookingStatus;

/**
 * Reads that feed a response carry {@code @EntityGraph} so the service is
 * fetched in the same query.
 *
 * <p>Without it the lazy {@code serviceOffering} proxy is still uninitialised
 * when Jackson serialises the response - the transaction has already closed and
 * {@code spring.jpa.open-in-view} is off - which fails with
 * LazyInitializationException. Fetching it up front also avoids one extra
 * query per booking in a list.
 */
public interface BookingRepository extends JpaRepository<Booking, Long> {

    /**
     * Core business rule: two bookings of the same service may not overlap.
     *
     * <p>Two half-open intervals [a1, a2) and [b1, b2) overlap exactly when
     * {@code a1 < b2 && a2 > b1}. Half-open is what makes a booking ending at
     * 10:00 and one starting at 10:00 not a conflict.
     *
     * <p>{@code excludedId} lets an existing booking be rescheduled without
     * conflicting with itself; pass a value no row can have when creating.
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

    @Query("select b.status as status, count(b) as bookings from Booking b group by b.status")
    List<StatusCount> countByStatus();

    @Query("""
            select s.id as serviceId, s.name as serviceName, count(b) as bookings,
                   sum(case when b.status = :completedStatus then 1L else 0L end) as completed
            from Booking b join b.serviceOffering s
            group by s.id, s.name
            order by count(b) desc, s.name asc, s.id asc
            """)
    List<ServiceCount> countByService(@Param("completedStatus") BookingStatus completedStatus);

    /**
     * Uses current service prices. Editing a service price also changes the
     * reported revenue for its past bookings.
     */
    @Query("select sum(b.serviceOffering.price) from Booking b where b.status = :status")
    Optional<BigDecimal> sumRevenueByStatus(@Param("status") BookingStatus status);

    interface StatusCount {
        BookingStatus getStatus();
        long getBookings();
    }

    interface ServiceCount {
        Long getServiceId();
        String getServiceName();
        long getBookings();
        long getCompleted();
    }

    long countByServiceOfferingId(Long serviceOfferingId);

    @EntityGraph(attributePaths = "serviceOffering")
    Optional<Booking> findWithServiceById(Long id);

    @EntityGraph(attributePaths = "serviceOffering")
    List<Booking> findByStatusOrderByStartsAtAsc(BookingStatus status);

    @EntityGraph(attributePaths = "serviceOffering")
    List<Booking> findAllByOrderByStartsAtAsc();

    @EntityGraph(attributePaths = "serviceOffering")
    List<Booking> findByServiceOfferingIdOrderByStartsAtAsc(Long serviceOfferingId);

    /**
     * Bookings of one service inside a time window, used to compute free slots.
     * No entity graph: the calculator only reads start and end times.
     */
    List<Booking> findByServiceOfferingIdAndStatusInAndStartsAtBetweenOrderByStartsAtAsc(
            Long serviceOfferingId,
            Collection<BookingStatus> statuses,
            LocalDateTime from,
            LocalDateTime to);
}
