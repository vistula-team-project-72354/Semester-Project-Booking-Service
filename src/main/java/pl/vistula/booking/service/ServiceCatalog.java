package pl.vistula.booking.service;

import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.vistula.booking.api.dto.ServiceOfferingRequest;
import pl.vistula.booking.api.error.ConflictException;
import pl.vistula.booking.api.error.NotFoundException;
import pl.vistula.booking.api.error.ServiceInUseException;
import pl.vistula.booking.domain.ServiceOffering;
import pl.vistula.booking.repository.BookingRepository;
import pl.vistula.booking.repository.ServiceOfferingRepository;

/** Everything the API does with the catalogue of bookable services. */
@Service
@Transactional(readOnly = true)
public class ServiceCatalog {

    private final ServiceOfferingRepository offerings;
    private final BookingRepository bookings;

    public ServiceCatalog(ServiceOfferingRepository offerings, BookingRepository bookings) {
        this.offerings = offerings;
        this.bookings = bookings;
    }

    public List<ServiceOffering> list(Boolean active) {
        return active == null
                ? offerings.findAllByOrderByNameAsc()
                : offerings.findByActiveOrderByNameAsc(active);
    }

    public ServiceOffering get(Long id) {
        return offerings.findById(id).orElseThrow(() -> NotFoundException.service(id));
    }

    /**
     * Like {@link #get}, but also refuses an inactive service.
     *
     * <p>404 would be wrong here: the service exists, it is simply closed for
     * booking, and the caller should be told the difference.
     */
    public ServiceOffering getBookable(Long id) {
        ServiceOffering offering = get(id);
        if (!offering.isActive()) {
            throw new ConflictException("Service " + id + " is not active and cannot be booked");
        }
        return offering;
    }

    @Transactional
    public ServiceOffering create(ServiceOfferingRequest request) {
        return offerings.save(new ServiceOffering(
                request.name(), request.durationMinutes(), request.price(), request.active()));
    }

    /** PUT semantics: a full replacement of every editable field. */
    @Transactional
    public ServiceOffering replace(Long id, ServiceOfferingRequest request) {
        ServiceOffering offering = get(id);
        offering.setName(request.name());
        offering.setDurationMinutes(request.durationMinutes());
        offering.setPrice(request.price());
        offering.setActive(request.active());
        return offerings.save(offering);
    }

    @Transactional
    public void delete(Long id) {
        ServiceOffering offering = get(id);
        long referencing = bookings.countByServiceOfferingId(id);
        if (referencing > 0) {
            throw new ServiceInUseException("Service " + id + " has " + referencing
                    + " booking(s) and cannot be deleted; deactivate it instead");
        }
        offerings.delete(offering);
    }
}
