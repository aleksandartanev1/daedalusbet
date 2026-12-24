package daedalus.daedalusbet;

import daedalus.daedalusbet.model.*;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.stringContainsInOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class MatchPagesTest {

    @Autowired
    MockMvc mvc;
    @Autowired
    EntityManager em;

    private Employee employee;
    private Season premierLeague;
    private Match scheduled;
    private Match live;

    @BeforeEach
    void seed() {
        employee = new Employee(0, "reporter", "reporter@example.com", "x", LocalDate.of(1990, 1, 1),
                EmployeeRole.EVENT_REPORTER);
        em.persist(employee);
        premierLeague = season("Test football", "Premier League");
        Season nba = season("Test basketball", "NBA");

        scheduled = match(premierLeague, "Arsenal", "Brighton", EventStatus.SCHEDULED, "2026-12-31T20:00");
        live = match(premierLeague, "Everton", "Fulham", EventStatus.LIVE, "2026-12-17T18:00");
        live.setHomeScore(2);
        live.setAwayScore(1);
        match(premierLeague, "Leeds", "Burnley", EventStatus.FINISHED, "2026-12-10T18:00");
        match(nba, "Lakers", "Celtics", EventStatus.SCHEDULED, "2027-01-01T00:00");

        BettingMarket open = market(scheduled, "Конечен исход", MarketStatus.OPEN);
        open.addOption("1", "1.85");
        open.addOption("X", "3.40").setResult(OptionResult.VOID);
        market(scheduled, "Над/Под 2.5 гола", MarketStatus.SUSPENDED).addOption("Над 2.5", "2.15");
        em.flush();
        em.clear();
    }

    @Test
    void searchShowsScheduledAndLiveByDefault() throws Exception {
        mvc.perform(get("/matches"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Arsenal – Brighton")))
                .andExpect(content().string(containsString("Everton – Fulham")))
                .andExpect(content().string(containsString("Lakers – Celtics")))
                .andExpect(content().string(not(containsString("Leeds – Burnley"))));
    }

    @Test
    void searchAppliesEveryFilter() throws Exception {
        Long sportId = premierLeague.getCompetition().getSport().getTopicId();
        Long competitionId = premierLeague.getCompetition().getCompetitionId();

        mvc.perform(get("/matches").param("sportId", sportId.toString())
                        .param("competitionId", competitionId.toString())
                        .param("status", "").param("day", "").param("club", ""))
                .andExpect(content().string(containsString("Arsenal – Brighton")))
                .andExpect(content().string(not(containsString("Lakers – Celtics"))));
        mvc.perform(get("/matches").param("status", "FINISHED"))
                .andExpect(content().string(containsString("Leeds – Burnley")))
                .andExpect(content().string(not(containsString("Arsenal – Brighton"))));
        mvc.perform(get("/matches").param("day", "2026-12-17"))
                .andExpect(content().string(containsString("Everton – Fulham")))
                .andExpect(content().string(not(containsString("Arsenal – Brighton"))));
        mvc.perform(get("/matches").param("club", "arsen"))
                .andExpect(content().string(containsString("Arsenal – Brighton")))
                .andExpect(content().string(not(containsString("Everton – Fulham"))));
    }

    @Test
    void matchShowsOnlyOpenMarketsWithPendingOptions() throws Exception {
        startsAt(LocalDateTime.now().plusDays(1));
        mvc.perform(get("/matches/" + scheduled.getEventId()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("1.85")))
                .andExpect(content().string(not(containsString("3.40"))))
                .andExpect(content().string(not(containsString("2.15"))));
        mvc.perform(get("/matches/999999")).andExpect(status().isNotFound());
    }

    @Test
    void betButtonIsShownToGuestsAndCustomers() throws Exception {
        startsAt(LocalDateTime.now().plusDays(1));
        String url = "/matches/" + scheduled.getEventId();
        String button = "/bets/new#event-" + scheduled.getEventId();

        mvc.perform(get(url)).andExpect(content().string(containsString(button)));
        mvc.perform(get(url).session(login("petar_k", "ROLE_CUSTOMER")))
                .andExpect(content().string(containsString(button)));
        mvc.perform(get(url).session(login("odds_ivana", "ROLE_ODDS_MANAGER")))
                .andExpect(content().string(containsString("1.85")))
                .andExpect(content().string(not(containsString(button))));
    }

    @Test
    void startedMatchHidesOddsAndBetButton() throws Exception {
        startsAt(LocalDateTime.now().minusMinutes(1));

        mvc.perform(get("/matches/" + scheduled.getEventId()))
                .andExpect(content().string(containsString("Нема отворени пазари")))
                .andExpect(content().string(not(containsString("1.85"))))
                .andExpect(content().string(not(containsString("Обложи се"))));
    }

    @Test
    void liveMatchOpensOnStats() throws Exception {
        mvc.perform(get("/matches/" + live.getEventId()))
                .andExpect(content().string(containsString("нема внесена статистика")));
        mvc.perform(get("/matches/" + live.getEventId()).param("tab", "markets"))
                .andExpect(content().string(containsString("Нема отворени пазари")));
    }

    @Test
    void statsAndLineupsShowPlayersByClub() throws Exception {
        performs("Ana", live.getHomeClub(), true, 90, 2);
        performs("Boris", live.getHomeClub(), false, 15, 0);
        performs("Viktor", live.getAwayClub(), true, 77, 1);
        em.flush();
        em.clear();

        mvc.perform(get("/matches/" + live.getEventId()).param("tab", "stats"))
                .andExpect(status().isOk())
                .andExpect(content().string(stringContainsInOrder(
                        "<h2>Everton</h2>", "Ana Test", "90", "2", "Boris Test", "<h2>Fulham</h2>", "Viktor Test", "77")))
                .andExpect(content().string(not(containsString("Test Test"))))
                .andExpect(content().string(containsString("Освежи")));
        mvc.perform(get("/matches/" + live.getEventId()).param("tab", "lineups"))
                .andExpect(content().string(stringContainsInOrder(
                        "<h2>Everton</h2>", "Ana Test", "Голман", "Стартер", "Boris Test", "Резерва",
                        "<h2>Fulham</h2>", "Viktor Test", "Стартер")));
    }

    @Test
    void statsAndLineupsShowMessageWithoutPlayers() throws Exception {
        mvc.perform(get("/matches/" + scheduled.getEventId()).param("tab", "stats"))
                .andExpect(content().string(containsString("нема внесена статистика")));
        mvc.perform(get("/matches/" + scheduled.getEventId()).param("tab", "lineups"))
                .andExpect(content().string(containsString("нема внесен состав")));
    }

    @Test
    void calendarIncludesLastDayAndOnlyScheduledMatches() throws Exception {
        mvc.perform(get("/matches/calendar").param("from", "2026-12-16").param("to", "2026-12-31"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Arsenal – Brighton")))
                .andExpect(content().string(not(containsString("Everton – Fulham"))))
                .andExpect(content().string(not(containsString("Lakers – Celtics"))));
        mvc.perform(get("/matches/calendar").param("from", "2026-12-31").param("to", "2026-12-16"))
                .andExpect(content().string(containsString("Крајниот датум")));
        mvc.perform(get("/matches/calendar")).andExpect(status().isOk());
    }

    @Test
    void liveShowsScoresOrMessage() throws Exception {
        mvc.perform(get("/matches/live"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("2 : 1")))
                .andExpect(content().string(not(containsString("Arsenal – Brighton"))));

        em.createQuery("select m from Match m where m.status = :status", Match.class)
                .setParameter("status", EventStatus.LIVE)
                .getResultList()
                .forEach(m -> m.setStatus(EventStatus.FINISHED));
        mvc.perform(get("/matches/live"))
                .andExpect(content().string(containsString("нема натпревари во живо")));
    }

    @Test
    void guestsCanOnlyReadMatches() throws Exception {
        mvc.perform(get("/dashboard")).andExpect(status().is3xxRedirection());
        mvc.perform(post("/matches")).andExpect(status().isForbidden());
    }

    private MockHttpSession login(String username, String role) {
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("SPRING_SECURITY_CONTEXT", new SecurityContextImpl(
                new UsernamePasswordAuthenticationToken(username, null, AuthorityUtils.createAuthorityList(role))));
        return session;
    }

    private void startsAt(LocalDateTime start) {
        em.find(Match.class, scheduled.getEventId()).setStartTimeDate(start);
        em.flush();
        em.clear();
    }

    private Season season(String sportName, String competitionName) {
        Sport sport = new Sport(sportName);
        em.persist(sport);
        Competition competition = new Competition(competitionName, "league", null, sport);
        em.persist(competition);
        Season season = new Season("2026/27", LocalDate.of(2026, 8, 1), LocalDate.of(2027, 6, 1), competition);
        em.persist(season);
        return season;
    }

    private Match match(Season season, String home, String away, EventStatus status, String start) {
        Match match = new Match();
        match.setName(home + " - " + away);
        match.setSeason(season);
        match.setHomeClub(club(home));
        match.setAwayClub(club(away));
        match.setStatus(status);
        match.setStartTimeDate(LocalDateTime.parse(start));
        match.setEnteredBy(employee);
        em.persist(match);
        return match;
    }

    private Club club(String name) {
        Club club = new Club(name, null, null, "England");
        em.persist(club);
        return club;
    }

    private void performs(String firstName, Club club, boolean started, int minutes, int goals) {
        Player player = new Player(firstName, "Test", LocalDate.of(2000, 1, 1), "England");
        player.getPositions().add(Position.GOALKEEPER);
        em.persist(player);
        Performs performs = new Performs(em.find(Match.class, live.getEventId()), player,
                em.find(Club.class, club.getClubId()));
        performs.setStarted(started);
        performs.setMinutes(minutes);
        performs.setGoals(goals);
        em.persist(performs);
    }

    private BettingMarket market(Match match, String name, MarketStatus status) {
        BettingMarket market = new BettingMarket(name, match, employee);
        market.setStatus(status);
        em.persist(market);
        return market;
    }
}
