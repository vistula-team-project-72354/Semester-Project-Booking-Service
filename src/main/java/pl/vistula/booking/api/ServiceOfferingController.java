package pl.vistula.booking.api;

import jakarta.validation.Valid;
import java.net.URI;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import pl.vistula.booking.api.dto.AvailabilityResponse;
import pl.vistula.booking.api.dto.ServiceOfferingRequest;
import pl.vistula.booking.api.dto.ServiceOfferingResponse;
import pl.vistula.booking.service.AvailabilityCalculator;
import pl.vistula.booking.service.ServiceCatalog;

@RestController
@RequestMapping("/api/services")
public class ServiceOfferingController {

    private final ServiceCatalog catalog;
    private final AvailabilityCalculator availability;
    private final Clock clock;

    public ServiceOfferingController(ServiceCatalog catalog,
                                     AvailabilityCalculator availability,
                                     Clock clock) {
        this.catalog = catalog;
        this.availability = availability;
        this.clock = clock;
    }

    @GetMapping
    public List<ServiceOfferingResponse> list(@RequestParam(required = false) Boolean active) {
        return catalog.list(active).stream().map(ServiceOfferingResponse::from).toList();
    }

    @GetMapping("/{id}")
    public ServiceOfferingResponse get(@PathVariable Long id) {
        return ServiceOfferingResponse.from(catalog.get(id));
    }

    @PostMapping
    public ResponseEntity<ServiceOfferingResponse> create(@Valid @RequestBody ServiceOfferingRequest request) {
        ServiceOfferingResponse created = ServiceOfferingResponse.from(catalog.create(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    /** Full replacement: every editable field is taken from the request body. */
    @PutMapping("/{id}")
    public ServiceOfferingResponse replace(@PathVariable Long id,
                                           @Valid @RequestBody ServiceOfferingRequest request) {
        return ServiceOfferingResponse.from(catalog.replace(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        catalog.delete(id);
        return ResponseEntity.noContent().build();
    }

    /** Free start times for this service. {@code date} defaults to today. */
    @GetMapping("/{id}/availability")
    public AvailabilityResponse availability(
            @PathVariable Long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return availability.forDate(id, date != null ? date : LocalDate.now(clock));
    }
}
