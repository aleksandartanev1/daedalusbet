package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.*;
import daedalus.daedalusbet.web.forms.PlayerStatsForm;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LiveMatchServiceTest {

    private final EventRepository eventRepository = mock(EventRepository.class);
    private final BettingMarketRepository marketRepository = mock(BettingMarketRepository.class);
    private final PlayedForRepository playedForRepository = mock(PlayedForRepository.class);
    private final PerformsRepository performsRepository = mock(PerformsRepository.class);
    private final EntityManager entityManager = mock(EntityManager.class);
    private final LiveMatchService service = new LiveMatchService(
            mock(MatchRepository.class), eventRepository, marketRepository);
    private final PlayerStatsService statsService = new PlayerStatsService(
            eventRepository, playedForRepository, performsRepository, entityManager);

    private final Employee reporter = employee(EmployeeRole.EVENT_REPORTER);
    private final Match match = new Match();
    private final Club home = club(4L);
    private final Club away = club(1L);
    private final Player player = new Player("Lamine", "Yamal", LocalDate.of(2007, 7, 13), "Spain");

    @BeforeEach
    void seed() {
        match.setEventId(4L);
        match.setHomeClub(home);
        match.setAwayClub(away);
        match.setStatus(EventStatus.SCHEDULED);
        match.setStartTimeDate(LocalDateTime.now().minusMinutes(5));
        player.setPlayerId(7L);
        when(eventRepository.lockById(4L)).thenReturn(Optional.of(match));
        when(playedForRepository.findSquads(List.of(home, away), match.getStartTimeDate().toLocalDate()))
                .thenReturn(List.of(new PlayedFor(player, home, LocalDate.of(2023, 4, 29))));
    }

    @Test
    void startSetsLiveScoreAndSuspendsMarkets() {
        service.start(4L, reporter);

        assertEquals(EventStatus.LIVE, match.getStatus());
        assertEquals(0, match.getHomeScore());
        assertEquals(0, match.getAwayScore());
        verify(marketRepository).changeStatusByEvent(match, MarketStatus.OPEN, MarketStatus.SUSPENDED);
        assertThrows(BettingException.class, () -> service.start(4L, reporter));
    }

    @Test
    void cannotStartTooEarlyOrAsOtherRole() {
        assertThrows(BettingException.class, () -> service.start(4L, employee(EmployeeRole.ODDS_MANAGER)));
        match.setStartTimeDate(LocalDateTime.now().plusHours(2));
        assertThrows(BettingException.class, () -> service.start(4L, reporter));
        assertEquals(EventStatus.SCHEDULED, match.getStatus());
        verifyNoInteractions(marketRepository);
    }

    @Test
    void updatesScoreOnlyWhileLive() {
        assertThrows(BettingException.class, () -> service.updateScore(4L, 1, 0, reporter));
        service.start(4L, reporter);
        service.updateScore(4L, 1, 0, reporter);
        assertEquals(1, match.getHomeScore());
        assertThrows(BettingException.class, () -> service.updateScore(4L, -1, 0, reporter));
        assertThrows(BettingException.class, () -> service.updateScore(4L, null, 0, reporter));
    }

    @Test
    void addsStatsForPlayerWhileLive() {
        live(1, 0);
        statsService.save(4L, 7L, form(20, 1, 0, 0), reporter);
        verify(entityManager).persist(any(Performs.class));
    }

    @Test
    void correctsExistingStatsAfterMatch() {
        live(1, 0);
        match.setStatus(EventStatus.FINISHED);
        assertStatsRejected("stats.error.not.editable", form(89, 0, 0, 0));

        Performs stats = new Performs(match, player, home);
        stats.setMinutes(90);
        when(performsRepository.findByMatch(match)).thenReturn(List.of(stats));
        statsService.save(4L, 7L, form(89, 1, 0, 1), reporter);

        assertEquals(89, stats.getMinutes());
        assertEquals(1, stats.getGoals());
        assertEquals(1, stats.getYellowCards());
        verify(entityManager, never()).persist(any(Performs.class));
    }

    @Test
    void rejectsStatsOutsideLimits() {
        assertStatsRejected("stats.error.not.editable", form(0, 0, 0, 0));
        live(2, 0);
        assertStatsRejected("stats.error.minutes", form(131, 0, 0, 0));
        assertStatsRejected("stats.error.minutes", form(null, 0, 0, 0));
        assertStatsRejected("stats.error.yellow", form(90, 0, 0, 3));
        assertStatsRejected("stats.error.goals", form(90, 3, 0, 0));
        assertStatsRejected("stats.error.assists", form(90, 0, 3, 0));
        when(performsRepository.goalsOfOthers(match, home, player)).thenReturn(2);
        assertStatsRejected("stats.error.goals", form(90, 1, 0, 0));
        assertThrows(BettingException.class, () -> statsService.save(4L, 99L, form(1, 0, 0, 0), reporter));
    }

    private void assertStatsRejected(String key, PlayerStatsForm form) {
        BettingException e = assertThrows(BettingException.class,
                () -> statsService.save(4L, 7L, form, reporter));
        assertEquals(key, e.getMessage());
    }

    private void live(int homeScore, int awayScore) {
        match.setStatus(EventStatus.LIVE);
        match.setHomeScore(homeScore);
        match.setAwayScore(awayScore);
    }

    private static PlayerStatsForm form(Integer minutes, int goals, int assists, int yellow) {
        PlayerStatsForm form = new PlayerStatsForm();
        form.setStarted(true);
        form.setMinutes(minutes);
        form.setGoals(goals);
        form.setAssists(assists);
        form.setYellowCards(yellow);
        return form;
    }

    private static Club club(Long id) {
        Club club = new Club("Club " + id, null, null, "Test");
        club.setClubId(id);
        return club;
    }

    private static Employee employee(EmployeeRole role) {
        return new Employee(9, "user", "user@example.com", "x", LocalDate.of(1990, 1, 1), role);
    }
}
