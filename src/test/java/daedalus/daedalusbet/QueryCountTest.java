package daedalus.daedalusbet;

import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class QueryCountTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    EntityManagerFactory entityManagerFactory;

    @ParameterizedTest
    @CsvSource({"/, 3", "/matches, 3", "/matches/calendar, 1", "/matches/live, 1", "/events, 2"})
    void listPagesDoNotQueryPerRow(String url, int maxQueries) throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        statistics.clear();

        mvc.perform(get(url)).andExpect(status().isOk());

        long queries = statistics.getPrepareStatementCount();
        assertTrue(queries <= maxQueries, url + ": " + queries);
    }
}
