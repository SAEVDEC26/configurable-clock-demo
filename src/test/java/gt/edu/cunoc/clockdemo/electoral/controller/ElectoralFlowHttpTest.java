package gt.edu.cunoc.clockdemo.electoral.controller;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class ElectoralFlowHttpTest {

    private static final String ROOT = "/api/elections";
    private static final String ELECTION = ROOT + "/http-demo";
    private static final String CREATE = """
            {
              "code": "http-demo",
              "partyRegistrationDeadline": "2027-01-31T23:59:59",
              "candidacyRegistrationDeadline": "2027-02-28T23:59:59",
              "voterRegistrationDeadline": "2027-05-31T23:59:59",
              "electionDayStart": "2027-06-27T07:00:00",
              "electionDayEnd": "2027-06-27T18:00:00"
            }
            """;

    @Autowired
    private MockMvc mvc;

    @Test
    void drivesElectionThroughHttpUsingSimulatedClock() throws Exception {
        try {
            create(CREATE.replace("2027-06-27T18:00:00", "2027-06-27T06:00:00"))
                    .andExpect(status().isBadRequest())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(400));

            create(CREATE).andExpect(status().isCreated()).andExpect(jsonPath("$.phase").value("CONFIGURACION"));

            mvc.perform(get(ELECTION))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value("http-demo"))
                    .andExpect(jsonPath("$.phase").value("CONFIGURACION"))
                    .andExpect(jsonPath("$.electionDayStart").value("2027-06-27T07:00:00"))
                    .andExpect(jsonPath("$.electionDayEnd").value("2027-06-27T18:00:00"));

            clock("2027-01-15T12:00:00");
            step("schedule").andExpect(status().isConflict())
                    .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                    .andExpect(jsonPath("$.status").value(409));
            step("parties").andExpect(status().isCreated()).andExpect(jsonPath("$.action").value("party-registered"));
            step("candidacies").andExpect(status().isCreated()).andExpect(jsonPath("$.action").value("candidacy-registered"));

            clock("2027-03-01T12:00:00");
            step("schedule").andExpect(status().isOk()).andExpect(jsonPath("$.phase").value("PROGRAMADA"));
            step("voters").andExpect(status().isCreated()).andExpect(jsonPath("$.action").value("voter-enrolled"));

            clock("2027-06-27T08:00:00");
            step("open").andExpect(status().isOk()).andExpect(jsonPath("$.phase").value("ABIERTA"));
            step("votes").andExpect(status().isCreated()).andExpect(jsonPath("$.action").value("vote-cast"));

            clock("2027-06-27T18:01:00");
            step("votes").andExpect(status().isConflict());
            step("close").andExpect(status().isOk()).andExpect(jsonPath("$.phase").value("CERRADA"));
            step("publish").andExpect(status().isOk()).andExpect(jsonPath("$.phase").value("PUBLICADA"));
        } finally {
            mvc.perform(post("/api/clock/reset"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.simulated").value(false));
        }
    }

    @Test
    void scalarServesStaticOpenApi32Specification() throws Exception {
        mvc.perform(get("/docs/api/openapi.yaml"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("openapi: 3.2.0")))
                .andExpect(content().string(containsString("'2027-06-27T07:00:00'")));

        mvc.perform(get("/scalar"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/docs/api/openapi.yaml")));
    }

    private ResultActions create(String json) throws Exception {
        return mvc.perform(post(ROOT).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private ResultActions step(String path) throws Exception {
        return mvc.perform(post(ELECTION + "/" + path));
    }

    private void clock(String dateTime) throws Exception {
        mvc.perform(put("/api/clock")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dateTime\":\"" + dateTime + "\"}"))
                .andExpect(status().isOk());
    }
}
