package pl.vistula.booking.api;

import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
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
import pl.vistula.booking.api.dto.BookingRequest;
import pl.vistula.booking.api.dto.BookingResponse;
import pl.vistula.booking.api.dto.BookingStatusRequest;
import pl.vistula.booking.domain.BookingStatus;
import pl.vistula.booking.service.BookingService;

@RestController
@RequestMapping("/api/bookings")
public class BookingController {

    private final BookingService bookings;

    public BookingController(BookingService bookings) {
        this.bookings = bookings;
    }

    @GetMapping
    public List<BookingResponse> list(@RequestParam(required = false) BookingStatus status,
                                      @RequestParam(required = false) Long serviceId) {
        return bookings.list(status, serviceId).stream().map(BookingResponse::from).toList();
    }

    @GetMapping("/{id}")
    public BookingResponse get(@PathVariable Long id) {
        return BookingResponse.from(bookings.get(id));
    }

    @PostMapping
    public ResponseEntity<BookingResponse> create(@Valid @RequestBody BookingRequest request) {
        BookingResponse created = BookingResponse.from(bookings.create(request));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(created.id())
                .toUri();
        return ResponseEntity.created(location).body(created);
    }

    /**
     * The only way to change a status.
     *
     * <p>A separate sub-resource rather than a field on PUT /api/bookings/{id}:
     * the lifecycle decides which changes are legal, so it must not be possible
     * to set a status as a side effect of editing a phone number.
     */
    @PutMapping("/{id}/status")
    public BookingResponse changeStatus(@PathVariable Long id,
                                        @Valid @RequestBody BookingStatusRequest request) {
        return BookingResponse.from(bookings.changeStatus(id, request.status()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        bookings.delete(id);
        return ResponseEntity.noContent().build();
    }
}
