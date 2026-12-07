package pl.vistula.booking.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDateTime;

/**
 * A booking request for one {@link ServiceOffering} at one point in time.
 *
 * <p>{@code startsAt} and {@code endsAt} are {@link LocalDateTime}, not
 * {@link Instant}: opening hours and appointments are wall-clock time in the
 * business's own timezone, and storing an absolute instant would make
 * "09:00 on Monday" shift whenever the offset changes.
 */
@Entity
@Table(name = "bookings")
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "service_offering_id", nullable = false)
    private ServiceOffering serviceOffering;

    @Column(name = "customer_name", nullable = false, length = 120)
    private String customerName;

    @Column(name = "customer_phone", nullable = false, length = 40)
    private String customerPhone;

    @Column(name = "customer_email", length = 160)
    private String customerEmail;

    @Column(name = "starts_at", nullable = false)
    private LocalDateTime startsAt;

    /** Always derived from the service duration, never taken from the client. */
    @Column(name = "ends_at", nullable = false)
    private LocalDateTime endsAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private BookingStatus status = BookingStatus.NEW;

    @Column(length = 500)
    private String note;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Booking() {
        // required by JPA
    }

    public Booking(ServiceOffering serviceOffering,
                   String customerName,
                   String customerPhone,
                   String customerEmail,
                   LocalDateTime startsAt,
                   String note) {
        this.serviceOffering = serviceOffering;
        this.customerName = customerName;
        this.customerPhone = customerPhone;
        this.customerEmail = customerEmail;
        this.startsAt = startsAt;
        this.endsAt = startsAt.plusMinutes(serviceOffering.getDurationMinutes());
        this.note = note;
        this.status = BookingStatus.NEW;
    }

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        if (createdAt == null) {
            createdAt = now;
        }
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    /**
     * Moves the booking to {@code target} if the lifecycle allows it.
     *
     * @throws IllegalStateException when the transition is not allowed; the web
     *                               layer turns this into HTTP 409
     */
    public void changeStatusTo(BookingStatus target) {
        if (!status.canTransitionTo(target)) {
            throw new IllegalStateException(
                    "Cannot change booking status from " + status + " to " + target);
        }
        this.status = target;
    }

    public Long getId() {
        return id;
    }

    public ServiceOffering getServiceOffering() {
        return serviceOffering;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }

    public LocalDateTime getEndsAt() {
        return endsAt;
    }

    public BookingStatus getStatus() {
        return status;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
