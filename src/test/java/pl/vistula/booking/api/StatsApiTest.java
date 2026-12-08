package pl.vistula.booking.api;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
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
class StatsApiTest {

    /** Far enough ahead that @Future always holds, whenever the suite runs. */
    private static final LocalDate DAY = LocalDate.now().plusDays(7);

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
    void returnsZeroStatisticsForEmptyDatabase() throws Exception {
        mockMvc.perform(get("/api/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBookings").value(0))
                .andExpect(jsonPath("$.byStatus.length()").value(4))
                .andExpect(jsonPath("$.byStatus.NEW").value(0))
                .andExpect(jsonPath("$.byStatus.CONFIRMED").value(0))
                .andExpect(jsonPath("$.byStatus.DECLINED").value(0))
                .andExpect(jsonPath("$.byStatus.DONE").value(0))
                .andExpect(jsonPath("$.byService").isEmpty())
                .andExpect(content().string(containsString("\"completedRevenue\":0.00")));
    }

    @Test
    void aggregatesBookingsAndRevenueInServiceOrder() throws Exception {
        Long haircut = addService("Haircut", "65.25");
        Long consultation = addService("Consultation", "25.10");
        Long colouring = addService("Colouring", "100.00");
        addService("Unused", "99.99");

        String finishedHaircut = book(haircut, "10:00");
        changeStatus(finishedHaircut, "CONFIRMED");
        changeStatus(finishedHaircut, "DONE");
        changeStatus(book(haircut, "11:00"), "CONFIRMED");

        String finishedConsultation = book(consultation, "12:00");
        changeStatus(finishedConsultation, "CONFIRMED");
        changeStatus(finishedConsultation, "DONE");
        changeStatus(book(colouring, "13:00"), "DECLINED");

        mockMvc.perform(get("/api/stats"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBookings").value(4))
                .andExpect(jsonPath("$.byStatus.NEW").value(0))
                .andExpect(jsonPath("$.byStatus.CONFIRMED").value(1))
                .andExpect(jsonPath("$.byStatus.DECLINED").value(1))
                .andExpect(jsonPath("$.byStatus.DONE").value(2))
                .andExpect(jsonPath("$.byService[0].serviceId").value(haircut.intValue()))
                .andExpect(jsonPath("$.byService[0].serviceName").value("Haircut"))
                .andExpect(jsonPath("$.byService[0].bookings").value(2))
                .andExpect(jsonPath("$.byService[0].completed").value(1))
                .andExpect(jsonPath("$.byService[1].serviceId").value(colouring.intValue()))
                .andExpect(jsonPath("$.byService[1].serviceName").value("Colouring"))
                .andExpect(jsonPath("$.byService[1].bookings").value(1))
                .andExpect(jsonPath("$.byService[1].completed").value(0))
                .andExpect(jsonPath("$.byService[2].serviceId").value(consultation.intValue()))
                .andExpect(jsonPath("$.byService[2].serviceName").value("Consultation"))
                .andExpect(jsonPath("$.byService[2].bookings").value(1))
                .andExpect(jsonPath("$.byService[2].completed").value(1))
                .andExpect(jsonPath("$.byService.length()").value(3))
                .andExpect(content().string(containsString("\"completedRevenue\":90.35")));
    }

    private Long addService(String name, String price) {
        return offerings.save(new ServiceOffering(name, 45, new BigDecimal(price), true)).getId();
    }

    private String book(Long serviceId, String time) throws Exception {
        return mockMvc.perform(post("/api/bookings")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"serviceId":%d,"customerName":"Anna Kowalska",
                                 "customerPhone":"+48 123 456 789","startsAt":"%sT%s:00"}
                                """.formatted(serviceId, DAY, time)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
    }

    private void changeStatus(String location, String target) throws Exception {
        mockMvc.perform(put(location + "/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"%s"}
                                """.formatted(target)))
                .andExpect(status().isOk());
    }
}
