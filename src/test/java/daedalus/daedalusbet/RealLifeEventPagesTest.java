package daedalus.daedalusbet;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class RealLifeEventPagesTest {

    private static final String RATE = "Central bank interest rate decision December 2026";
    private static final String BUDGET = "Parliament adopts 2027 budget";
    private static final String INFLATION = "Inflation below 3% in November 2026";

    @Autowired
    MockMvc mvc;

    @Test
    void searchShowsEventsByLatestDeadline() throws Exception {
        mvc.perform(get("/events").param("topicId", ""))
                .andExpect(status().isOk())
                .andExpect(content().string(stringContainsInOrder("Economy", "Politics", BUDGET, RATE, INFLATION)));
    }

    @Test
    void searchFiltersByTopic() throws Exception {
        mvc.perform(get("/events").param("topicId", "3"))
                .andExpect(content().string(containsString(BUDGET)))
                .andExpect(content().string(not(containsString(RATE))));
    }

    @Test
    void openEventShowsRulesSourceAndOutcomes() throws Exception {
        mvc.perform(get("/events/6"))
                .andExpect(status().isOk())
                .andExpect(content().string(stringContainsInOrder(
                        "published in the official gazette", "Official gazette", "30.12.2026 23:59",
                        "Budget adopted by 31 Dec (Отворен)", "Yes", "1.70", "Во очекување")))
                .andExpect(content().string(not(containsString("Образложение"))));
    }

    @Test
    void resolvedEventShowsNoteAndResults() throws Exception {
        mvc.perform(get("/events/9"))
                .andExpect(status().isOk())
                .andExpect(content().string(stringContainsInOrder(
                        "the final report shows 2.8%", "Yes", "Добитен", "No", "Губитен")));
    }

    @Test
    void missingEventOrMatchIsNotFound() throws Exception {
        mvc.perform(get("/events/999999")).andExpect(status().isNotFound());
        mvc.perform(get("/events/1")).andExpect(status().isNotFound());
    }

    @Test
    void archiveShowsNewestFirstAndIncludesLastDay() throws Exception {
        mvc.perform(get("/events/archive").param("from", "2026-12-01").param("to", "2026-12-05"))
                .andExpect(status().isOk())
                .andExpect(content().string(stringContainsInOrder(RATE, INFLATION)))
                .andExpect(content().string(not(containsString(BUDGET))));
        mvc.perform(get("/events/archive").param("from", "2026-12-01").param("to", "2026-12-04"))
                .andExpect(content().string(containsString(INFLATION)))
                .andExpect(content().string(not(containsString(RATE))));
    }

    @Test
    void archiveShowsMessages() throws Exception {
        mvc.perform(get("/events/archive").param("from", "2026-01-01").param("to", "2026-01-31"))
                .andExpect(content().string(containsString("Нема разрешени настани")));
        mvc.perform(get("/events/archive").param("from", "2026-12-31").param("to", "2026-12-01"))
                .andExpect(content().string(containsString("Крајниот датум")));
        mvc.perform(get("/events/archive")).andExpect(status().isOk());
    }

    @Test
    void guestsCanOnlyReadEvents() throws Exception {
        mvc.perform(post("/events")).andExpect(status().isForbidden());
    }
}
