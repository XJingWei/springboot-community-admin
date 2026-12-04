package org.community.communityadmin;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:admin-test;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class ReportFlowTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired ReportService reports;

    @Test
    void decisionMovesQueueStateAndRecordsAuditEvent() throws Exception {
        String body = mvc.perform(post("/api/reports").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"subject":"重复发帖","sourceRef":"post:12","reason":"同一主题连续出现"}
                        """)).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        long id = json.readTree(body).get("id").asLong();
        String path = "/api/reports/" + id;
        String decision = """
                {"version":0,"outcome":"RESOLVED","reviewer":"operator","note":"已核对"}
                """;
        mvc.perform(post(path + "/decisions").contentType(MediaType.APPLICATION_JSON).content(decision))
                .andExpect(status().isOk()).andExpect(jsonPath("$.state").value("RESOLVED"));
        mvc.perform(post(path + "/decisions").contentType(MediaType.APPLICATION_JSON).content(decision))
                .andExpect(status().isConflict());
        mvc.perform(get(path + "/history")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].reviewer").value("operator"));
    }

    @Test
    void competingDecisionsCreateOnlyOneAuditEvent() throws Exception {
        long id = reports.create(new ReportController.NewReport("测试举报", "post:2", "待核对")).id();
        var pool = Executors.newFixedThreadPool(2);
        try {
            List<Callable<Integer>> requests = List.of(
                    () -> decide(id, ReportService.Outcome.RESOLVED),
                    () -> decide(id, ReportService.Outcome.DISMISSED));
            var results = pool.invokeAll(requests, 10, TimeUnit.SECONDS);
            assertThat(List.of(results.get(0).get(), results.get(1).get())).containsExactlyInAnyOrder(200, 409);
            assertThat(reports.history(id)).hasSize(1);
        } finally {
            pool.shutdownNow();
        }
    }

    private int decide(long id, ReportService.Outcome outcome) {
        try {
            reports.review(id, new ReportController.Review(0, outcome, "operator", "已复核"));
            return 200;
        } catch (ResponseStatusException e) {
            return e.getStatusCode().value();
        }
    }
}
