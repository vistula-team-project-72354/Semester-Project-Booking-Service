package pl.vistula.booking.api;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/**
 * The interface and the API are served from one origin, so the pages need no
 * CORS configuration and no second host. This test guards that: if the static
 * resources stop being packaged, the API tests would still pass and the
 * application would silently become a blank page.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class StaticContentTest {

    @Autowired
    private MockMvc mockMvc;

    /**
     * The root is a forward to the welcome page, and MockMvc does not follow
     * forwards, so there is no body or content type to assert here - only that
     * the forward is set up. The page itself is checked below.
     */
    @Test
    void forwardsTheRootToTheBookingPage() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));
    }

    @Test
    void servesTheBookingPage() throws Exception {
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/html"));
    }

    @Test
    void servesTheAdminPage() throws Exception {
        mockMvc.perform(get("/admin.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/html"));
    }

    @Test
    void servesStylesheetAndScripts() throws Exception {
        mockMvc.perform(get("/css/styles.css"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/css"));

        mockMvc.perform(get("/js/api.js")).andExpect(status().isOk());
        mockMvc.perform(get("/js/ui.js")).andExpect(status().isOk());
        mockMvc.perform(get("/js/booking.js")).andExpect(status().isOk());
        mockMvc.perform(get("/js/admin.js")).andExpect(status().isOk());
    }
}
