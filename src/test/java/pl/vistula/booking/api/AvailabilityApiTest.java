package pl.vistula.booking.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import pl.vistula.booking.domain.Booking;
import pl.vistula.booking.domain.BookingStatus;
import pl.vistula.booking.domain.ServiceOffering;
import pl.vistula.booking.repository.BookingRepository;
import pl.vistula.booking.repository.ServiceOfferingRepository;

/**
 * Availability is asserted against a frozen clock, so the expected slot list is
 * a fixed number rather than something that changes during the day.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AvailabilityApiTest {

    private static final LocalDate DAY = LocalDate.of(2027, 3, 1);

    @TestConfiguration
    static class FrozenClock {

        /**
         * 12:20 on the day under test, in UTC.
         *
         * <p>Not named clock(): a bean definition reusing the name from
         * ClockConfiguration is rejected outright, whatever @Primary says.
         * A different name plus @Primary is what actually wins the injection.
         */
        @Bean
        @Primary
        Clock fixedClock() {
            return Clock.fixed(Instant.parse("2027-03-01T12:20:00Z"), ZoneOffset.UTC);
        }
    }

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
                new ServiceOffering("Consultation", 30, new BigDecimal("40.00"), true)).getId();
    }

    /**
     * Opening 09:00-18:00, 30-minute service, 15-minute step: start times run
     * 09:00..17:30, which is 35 candidates. The clock says 12:20, so everything
     * from 12:30 onwards survives - 21 slots.
     */
    @Test
    void offersOnlyFutureSlotsForToday() throws Exception {
        mockMvc.perform(get("/api/services/" + serviceId + "/availability")
                        .param("date", DAY.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durationMinutes").value(30))
                .andExpect(jsonPath("$.slotStepMinutes").value(15))
                .andExpect(jsonPath("$.opensAt").value("09:00:00"))
                .andExpect(jsonPath("$.closesAt").value("18:00:00"))
                .andExpect(jsonPath("$.freeSlots.length()").value(21))
                .andExpect(jsonPath("$.freeSlots[0]").value("12:30:00"))
                .andExpect(jsonPath("$.freeSlots[20]").value("17:30:00"));
    }

    /**
     * A booking from 13:00 to 13:30 removes exactly the three candidates that
     * overlap it. 12:30 stays, because it ends at 13:00, and 13:30 stays,
     * because it starts when the booking ends.
     */
    @Test
    void removesSlotsOverlappingAnExistingBooking() throws Exception {
        bookings.save(new Booking(offerings.findById(serviceId).orElseThrow(),
                "Anna", "+48123456789", null, DAY.atTime(13, 0), null));

        mockMvc.perform(get("/api/services/" + serviceId + "/availability")
                        .param("date", DAY.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.freeSlots.length()").value(18))
                .andExpect(jsonPath("$.freeSlots").value(org.hamcrest.Matchers.hasItems("12:30:00", "13:30:00")))
                .andExpect(jsonPath("$.freeSlots").value(
                        org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItems("12:45:00", "13:00:00", "13:15:00"))));
    }

    /** A declined booking frees its slot again, so nothing is removed. */
    @Test
    void ignoresDeclinedBookings() throws Exception {
        Booking declined = new Booking(offerings.findById(serviceId).orElseThrow(),
                "Anna", "+48123456789", null, DAY.atTime(13, 0), null);
        declined.changeStatusTo(BookingStatus.DECLINED);
        bookings.save(declined);

        mockMvc.perform(get("/api/services/" + serviceId + "/availability")
                        .param("date", DAY.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.freeSlots.length()").value(21));
    }

    /** A whole future day is offered from opening time, not from "now". */
    @Test
    void offersEverySlotOnALaterDay() throws Exception {
        mockMvc.perform(get("/api/services/" + serviceId + "/availability")
                        .param("date", DAY.plusDays(1).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.freeSlots.length()").value(35))
                .andExpect(jsonPath("$.freeSlots[0]").value("09:00:00"));
    }

    @Test
    void returnsNotFoundForUnknownService() throws Exception {
        mockMvc.perform(get("/api/services/999999/availability").param("date", DAY.toString()))
                .andExpect(status().isNotFound());
    }
}
