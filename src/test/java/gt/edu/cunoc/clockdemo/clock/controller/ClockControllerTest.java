package gt.edu.cunoc.clockdemo.clock.controller;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.startsWith;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import gt.edu.cunoc.clockdemo.clock.ConfigurableClock;
import gt.edu.cunoc.clockdemo.clock.config.ClockConfiguration;
import java.time.LocalDateTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(ClockController.class)
@Import(ClockConfiguration.class)
class ClockControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ConfigurableClock configurableClock;

    @BeforeEach
    void setUp() {
        configurableClock.reset();
    }

    @Test
    void getClockReturnsCurrentStatus() throws Exception {
        mockMvc.perform(get("/api/clock"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zone", is("America/Guatemala")))
                .andExpect(jsonPath("$.offsetSeconds", is(0)))
                .andExpect(jsonPath("$.simulated", is(false)));
    }

    @Test
    void putClockSetsSimulatedDateTime() throws Exception {
        mockMvc.perform(put("/api/clock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dateTime": "2027-06-27T07:00:00"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.applicationTime", startsWith("2027-06-27T07:00:00")))
                .andExpect(jsonPath("$.zone", is("America/Guatemala")))
                .andExpect(jsonPath("$.simulated", is(true)));
    }

    @Test
    void putClockRejectsMissingDateTime() throws Exception {
        mockMvc.perform(put("/api/clock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void putClockRejectsUtcSuffixWithoutChangingOffset() throws Exception {
        configurableClock.setSimulatedTime(LocalDateTime.parse("2000-01-03T12:00:00"));
        var before = configurableClock.snapshot().offset();

        mockMvc.perform(put("/api/clock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dateTime":"2027-06-27T07:00:00Z"}
                                """))
                .andExpect(status().isBadRequest());

        assertEquals(before, configurableClock.snapshot().offset());
    }

    @Test
    void postResetRestoresRealTime() throws Exception {
        configurableClock.setSimulatedTime(LocalDateTime.of(2027, 6, 27, 7, 0, 0));

        mockMvc.perform(post("/api/clock/reset"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.offsetSeconds", is(0)))
                .andExpect(jsonPath("$.simulated", is(false)));
    }
}
