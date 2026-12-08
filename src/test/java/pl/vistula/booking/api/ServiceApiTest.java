package pl.vistula.booking.api;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
import pl.vistula.booking.domain.Booking;
import pl.vistula.booking.domain.ServiceOffering;
import pl.vistula.booking.repository.BookingRepository;
import pl.vistula.booking.repository.ServiceOfferingRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ServiceApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ServiceOfferingRepository offerings;

    @Autowired
    private BookingRepository bookings;

    @BeforeEach
    void clearDatabase() {
        bookings.deleteAll();
        offerings.deleteAll();
    }

    @Test
    void createsServiceAndReturnsLocation() throws Exception {
        mockMvc.perform(post("/api/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"Haircut","durationMinutes":45,"price":65.00,"active":true}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("Haircut"))
                .andExpect(jsonPath("$.durationMinutes").value(45))
                .andExpect(jsonPath("$.active").value(true));

        assertThat(offerings.count()).isEqualTo(1);
    }

    @Test
    void rejectsInvalidServiceWithFieldDetails() throws Exception {
        mockMvc.perform(post("/api/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"","durationMinutes":2,"price":-5,"active":true}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.fields[*].field")
                        .value(org.hamcrest.Matchers.hasItems("name", "durationMinutes", "price")));
    }

    @Test
    void filtersByActiveFlag() throws Exception {
        offerings.save(new ServiceOffering("Active one", 30, new BigDecimal("10.00"), true));
        offerings.save(new ServiceOffering("Archived one", 30, new BigDecimal("10.00"), false));

        mockMvc.perform(get("/api/services").param("active", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Active one"));

        mockMvc.perform(get("/api/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void putReplacesEveryEditableField() throws Exception {
        ServiceOffering saved = offerings.save(
                new ServiceOffering("Before", 30, new BigDecimal("10.00"), true));

        mockMvc.perform(put("/api/services/" + saved.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"After","durationMinutes":90,"price":123.45,"active":false}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("After"))
                .andExpect(jsonPath("$.durationMinutes").value(90))
                .andExpect(jsonPath("$.active").value(false));
    }

    @Test
    void deletesServiceWithoutBookings() throws Exception {
        ServiceOffering saved = offerings.save(
                new ServiceOffering("Doomed", 30, new BigDecimal("10.00"), true));

        mockMvc.perform(delete("/api/services/" + saved.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/services/" + saved.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void refusesToDeleteServiceThatStillHasBookings() throws Exception {
        ServiceOffering saved = offerings.save(
                new ServiceOffering("Busy", 30, new BigDecimal("10.00"), true));
        bookings.save(new Booking(saved, "Anna", "+48123456789", null,
                LocalDate.now().plusDays(3).atTime(10, 0), null));

        mockMvc.perform(delete("/api/services/" + saved.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value(
                        org.hamcrest.Matchers.containsString("deactivate it instead")));

        assertThat(offerings.count()).isEqualTo(1);
    }

    @Test
    void returnsNotFoundForUnknownService() throws Exception {
        mockMvc.perform(get("/api/services/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void returnsBadRequestForNonNumericId() throws Exception {
        mockMvc.perform(get("/api/services/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
