package pl.vistula.booking.api;

import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import pl.vistula.booking.domain.ServiceOffering;
import pl.vistula.booking.repository.BookingRepository;
import pl.vistula.booking.repository.ServiceOfferingRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookingApiTest {

    /** Far enough ahead that @Future always holds, whenever the suite runs. */
    private static final LocalDate DAY = LocalDate.now().plusDays(7);

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ServiceOfferingRepository offerings;

    @Autowired
    private BookingRepository bookings;

    private Long serviceId;

    @BeforeEach
    void seedOneService() {
        bookings.deleteAll();
        offerings.deleteAll();
        serviceId = offerings.save(
                new ServiceOffering("Haircut", 45, new BigDecimal("65.00"), true)).getId();
    }

    private String bookingJson(Long service, String time) {
        return """
                {"serviceId":%d,"customerName":"Anna Kowalska","customerPhone":"+48 123 456 789",
                 "customerEmail":"anna@example.com","startsAt":"%sT%s:00","note":"first visit"}
                """.formatted(service, DAY, time);
    }

    private void book(String time) throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(serviceId, time)))
                .andExpect(status().isCreated());
    }

    @Test
    void createsBookingAsNewAndDerivesEnd() throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(serviceId, "10:00")))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.startsAt").value(DAY + "T10:00:00"))
                .andExpect(jsonPath("$.endsAt").value(DAY + "T10:45:00"))
                .andExpect(jsonPath("$.service.name").value("Haircut"));
    }

    @Test
    void refusesOverlappingBooking() throws Exception {
        book("10:00");

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(serviceId, "10:30")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    /** The half-open interval rule: ending at 10:45 does not block starting at 10:45. */
    @Test
    void allowsBookingThatStartsExactlyWhenAnotherEnds() throws Exception {
        book("10:00");
        book("10:45");
    }

    @Test
    void allowsBookingEndingExactlyAtClosingTime() throws Exception {
        book("17:15");
    }

    @Test
    void refusesBookingThatWouldRunPastClosingTime() throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(serviceId, "17:30")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("end by 18:00")));
    }

    @Test
    void refusesBookingBeforeOpeningTime() throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(serviceId, "08:00")))
                .andExpect(status().isConflict());
    }

    @Test
    void refusesBookingForInactiveService() throws Exception {
        Long archived = offerings.save(
                new ServiceOffering("Archived", 30, new BigDecimal("10.00"), false)).getId();

        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(archived, "11:00")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("not active")));
    }

    @Test
    void returnsNotFoundForUnknownService() throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(999999L, "11:00")))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsPastStartAndMalformedPhone() throws Exception {
        String body = """
                {"serviceId":%d,"customerName":"Anna","customerPhone":"abc",
                 "startsAt":"2020-01-01T10:00:00"}
                """.formatted(serviceId);

        mockMvc.perform(post("/api/bookings").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields[*].field").value(hasItems("startsAt", "customerPhone")));
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceId\":"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void walksTheLifecycleFromNewToDone() throws Exception {
        String location = mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(serviceId, "12:00")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        String id = location.substring(location.lastIndexOf('/') + 1);

        mockMvc.perform(put("/api/bookings/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"CONFIRMED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        mockMvc.perform(put("/api/bookings/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DONE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DONE"));
    }

    @Test
    void refusesTransitionTheLifecycleForbids() throws Exception {
        String location = mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(serviceId, "13:00")))
                .andReturn().getResponse().getHeader("Location");
        String id = location.substring(location.lastIndexOf('/') + 1);

        mockMvc.perform(put("/api/bookings/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DONE\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("from NEW to DONE")));
    }

    @Test
    void rejectsUnknownStatusValue() throws Exception {
        String location = mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(serviceId, "14:00")))
                .andReturn().getResponse().getHeader("Location");
        String bookingId = location.substring(location.lastIndexOf('/') + 1);

        mockMvc.perform(put("/api/bookings/" + bookingId + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"MAYBE\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void declinedBookingReleasesItsSlot() throws Exception {
        String location = mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(serviceId, "15:00")))
                .andReturn().getResponse().getHeader("Location");
        String id = location.substring(location.lastIndexOf('/') + 1);

        mockMvc.perform(put("/api/bookings/" + id + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"DECLINED\"}"))
                .andExpect(status().isOk());

        // The same time is bookable again, because DECLINED does not hold a slot.
        book("15:00");
    }

    @Test
    void filtersByStatus() throws Exception {
        book("09:00");
        book("11:00");

        mockMvc.perform(get("/api/bookings").param("status", "NEW"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mockMvc.perform(get("/api/bookings").param("status", "DONE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void deletesBookingThenReportsItMissing() throws Exception {
        String location = mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bookingJson(serviceId, "16:00")))
                .andReturn().getResponse().getHeader("Location");
        String id = location.substring(location.lastIndexOf('/') + 1);

        mockMvc.perform(delete("/api/bookings/" + id)).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/bookings/" + id)).andExpect(status().isNotFound());
    }

    /**
     * Only the status code is asserted: the method-not-supported error is raised
     * before a controller is chosen, so the package-scoped advice cannot attach
     * an ApiError body to it. See ApiExceptionHandler.
     */
    @Test
    void reportsMethodNotAllowed() throws Exception {
        mockMvc.perform(patch("/api/bookings/1"))
                .andExpect(status().isMethodNotAllowed());
    }
}
