package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.*;
import daedalus.daedalusbet.web.forms.MatchForm;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EventManagementServiceTest {

    private final SeasonRepository seasonRepository = mock(SeasonRepository.class);
    private final ClubRepository clubRepository = mock(ClubRepository.class);
    private final EventRepository eventRepository = mock(EventRepository.class);
    private final BettingMarketRepository marketRepository = mock(BettingMarketRepository.class);
    private final EventManagementService service = new EventManagementService(
            seasonRepository, clubRepository, mock(TopicRepository.class), eventRepository,
            marketRepository, mock(MatchRepository.class));

    private final Employee reporter = employee(9, EmployeeRole.EVENT_REPORTER);
    private final Employee oddsManager = employee(3, EmployeeRole.ODDS_MANAGER);
    private final LocalDateTime future = LocalDateTime.now().plusDays(10);
    private final Season season = new Season("2026/27", LocalDate.now().minusDays(30),
            LocalDate.now().plusDays(60), null);

    @BeforeEach
    void seed() {
        season.setSeasonId(1L);
        season.getClubs().add(club(1L, "Arsenal"));
        season.getClubs().add(club(5L, "Manchester City"));
        club(3L, "Real Madrid");
        when(seasonRepository.findById(1L)).thenReturn(Optional.of(season));
        when(eventRepository.save(any(Event.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void createsScheduledMatchWithChatRoom() {
        MatchForm form = form(1L, 5L, future, " 18 ");
        assertEquals(Map.of(), service.validateMatch(form));

        Match match = service.createMatch(form, reporter);

        assertEquals("Arsenal – Manchester City", match.getName());
        assertEquals(EventStatus.SCHEDULED, match.getStatus());
        assertEquals(future, match.getStartTimeDate());
        assertEquals("18", match.getRound());
        assertSame(season, match.getSeason());
        assertSame(reporter, match.getEnteredBy());
        assertTrue(match.getChatRoom().isOpen());
        verify(eventRepository).save(match);
    }

    @Test
    void validatesNewMatch() {
        assertEquals("manage.error.season", service.validateMatch(new MatchForm()).get("seasonId"));
        assertEquals("manage.error.club.same",
                service.validateMatch(form(1L, 1L, future, "18")).get("awayClubId"));
        assertEquals("manage.error.club.season",
                service.validateMatch(form(1L, 3L, future, "18")).get("awayClubId"));
        assertEquals("manage.error.start.future",
                service.validateMatch(form(1L, 5L, LocalDateTime.now().minusDays(1), "18")).get("startTime"));
        assertEquals("manage.error.round",
                service.validateMatch(form(1L, 5L, future, " ")).get("round"));
        assertEquals("manage.error.round",
                service.validateMatch(form(1L, 5L, future, "x".repeat(51))).get("round"));
    }

    @Test
    void reschedulesPostponedMatchAndSuspendsOpenMarkets() {
        Match match = match(EventStatus.POSTPONED);

        service.rescheduleMatch(8L, future, reporter);

        assertEquals(EventStatus.SCHEDULED, match.getStatus());
        assertEquals(future, match.getStartTimeDate());
        verify(marketRepository).changeStatusByEvent(match, MarketStatus.OPEN, MarketStatus.SUSPENDED);
    }

    @Test
    void acceptsLastDayOfSeason() {
        Match match = match(EventStatus.POSTPONED);

        service.rescheduleMatch(8L, season.getEndDate().atTime(21, 0), reporter);

        assertEquals(EventStatus.SCHEDULED, match.getStatus());
    }

    @Test
    void rejectsInvalidDate() {
        match(EventStatus.POSTPONED);
        assertRejected("manage.error.start.future", null, reporter);
        assertRejected("manage.error.start.future", LocalDateTime.now().minusDays(1), reporter);
        assertRejected("manage.error.start.season", season.getEndDate().plusDays(1).atStartOfDay(), reporter);
    }

    @Test
    void rejectsMatchThatIsNotPostponed() {
        for (EventStatus status : EventStatus.values()) {
            if (status != EventStatus.POSTPONED) {
                match(status);
                assertRejected("manage.error.not.postponed", future, reporter);
            }
        }
    }

    @Test
    void onlyEventReporterManagesSchedule() {
        match(EventStatus.POSTPONED);
        assertRejected("error.event.reporter.only", future, oddsManager);
        assertThrows(BettingException.class,
                () -> service.createMatch(form(1L, 5L, future, "18"), oddsManager));
        verify(eventRepository, never()).save(any(Event.class));
    }

    private void assertRejected(String key, LocalDateTime start, Employee employee) {
        BettingException e = assertThrows(BettingException.class,
                () -> service.rescheduleMatch(8L, start, employee));
        assertEquals(key, e.getMessage());
        verifyNoInteractions(marketRepository);
    }

    private Match match(EventStatus status) {
        Match match = new Match();
        match.setEventId(8L);
        match.setSeason(season);
        match.setStatus(status);
        match.setStartTimeDate(LocalDateTime.now().minusDays(1));
        when(eventRepository.lockById(8L)).thenReturn(Optional.of(match));
        return match;
    }

    private MatchForm form(Long home, Long away, LocalDateTime start, String round) {
        MatchForm form = new MatchForm();
        form.setSeasonId(1L);
        form.setHomeClubId(home);
        form.setAwayClubId(away);
        form.setStartTime(start);
        form.setRound(round);
        return form;
    }

    private Club club(Long id, String name) {
        Club club = new Club(name, null, null, "Test");
        club.setClubId(id);
        when(clubRepository.findById(id)).thenReturn(Optional.of(club));
        return club;
    }

    private static Employee employee(long id, EmployeeRole role) {
        return new Employee(id, "user" + id, "user" + id + "@example.com", "x", LocalDate.of(1990, 1, 1), role);
    }
}
