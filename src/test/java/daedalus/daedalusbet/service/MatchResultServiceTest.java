package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class MatchResultServiceTest {

    private final EventRepository eventRepository = mock(EventRepository.class);
    private final BetRepository betRepository = mock(BetRepository.class);
    private final TransactionRepository transactionRepository = mock(TransactionRepository.class);
    private final MatchResultService service = new MatchResultService(eventRepository, betRepository,
            new EventSettlementService(mock(BetOptionRepository.class), betRepository,
                    mock(CustomerRepository.class),
                    new EventCorrectionService(betRepository, eventRepository, transactionRepository)));

    private final Employee reporter = employee(EmployeeRole.EVENT_REPORTER);
    private final Match match = new Match();

    @BeforeEach
    void seed() {
        match.setEventId(2L);
        match.setStatus(EventStatus.LIVE);
        match.setStartTimeDate(LocalDateTime.now().minusHours(2));
        match.setChatRoom(new ChatRoom(match, LocalDateTime.now()));
        when(eventRepository.lockById(2L)).thenReturn(Optional.of(match));
    }

    @Test
    void scoreDecidesKnownMarkets() {
        assertEquals("1", MarketType.FULL_TIME_RESULT.winningOption(2, 1));
        assertEquals("X", MarketType.FULL_TIME_RESULT.winningOption(0, 0));
        assertEquals("2", MarketType.FULL_TIME_RESULT.winningOption(0, 1));
        assertEquals("Под 2.5", MarketType.OVER_UNDER_2_5.winningOption(1, 1));
        assertEquals("Над 2.5", MarketType.OVER_UNDER_2_5.winningOption(3, 0));
        assertEquals("Под 3.5", MarketType.OVER_UNDER_3_5.winningOption(3, 0));
        assertEquals("Над 3.5", MarketType.OVER_UNDER_3_5.winningOption(2, 2));
        assertEquals("Да", MarketType.BOTH_TEAMS_TO_SCORE.winningOption(1, 1));
        assertEquals("Не", MarketType.BOTH_TEAMS_TO_SCORE.winningOption(4, 0));
        assertEquals("Не", MarketType.GG_AND_3.winningOption(1, 1));
        assertEquals("Да", MarketType.GG_AND_3.winningOption(2, 1));
        for (MarketType type : MarketType.values()) {
            if (type.isForMatch()) {
                for (int home = 0; home < 5; home++) {
                    for (int away = 0; away < 5; away++) {
                        assertTrue(type.getOptions().contains(type.winningOption(home, away)));
                    }
                }
            }
        }
    }

    @Test
    void finalResultSettlesMarketsAndOpenBets() {
        BettingMarket known = market(1L, "Конечен исход", "1", "X", "2");
        BettingMarket manual = market(2L, "Match Winner", "Manchester City win", "Draw", "Arsenal win");
        Bet winning = bet("10.00", option(known, 2));
        Bet losing = bet("10.00", option(manual, 0));
        openBets(winning, losing);
        assertEquals(List.of(manual), service.manualMarkets(match));

        service.finish(2L, 0, 1, Map.of(2L, 22L), reporter);

        assertEquals(EventStatus.FINISHED, match.getStatus());
        assertEquals(1, match.getAwayScore());
        assertEquals(OptionResult.WON, option(known, 2).getResult());
        assertEquals(OptionResult.LOST, option(known, 0).getResult());
        assertEquals(OptionResult.WON, option(manual, 2).getResult());
        assertEquals(MarketStatus.SETTLED, manual.getStatus());
        assertEquals("closed", match.getChatRoom().getStatus());
        assertEquals(BetStatus.WON, winning.getStatus());
        assertEquals(new BigDecimal("20.00"), winning.getCustomer().getBalance());
        assertEquals(BetStatus.LOST, losing.getStatus());
        verify(transactionRepository, times(1)).save(any());
        assertThrows(BettingException.class, () -> service.finish(2L, 0, 1, Map.of(), reporter));
    }

    @Test
    void alreadyVoidedMarketStaysVoid() {
        BettingMarket voided = market(1L, "Конечен исход", "1", "X", "2");
        voided.setStatus(MarketStatus.SETTLED);
        voided.getOptions().forEach(o -> o.setResult(OptionResult.VOID));

        service.finish(2L, 1, 0, Map.of(), reporter);

        assertEquals(OptionResult.VOID, option(voided, 0).getResult());
    }

    @Test
    void rejectsInvalidResult() {
        BettingMarket manual = market(2L, "Match Winner", "Home", "Draw", "Away");
        assertRejected("dispute.error.outcome.markets", 1, 0, reporter);
        assertRejected("live.error.score", -1, 0, reporter);
        assertRejected("live.error.score", null, 0, reporter);
        assertRejected("error.event.reporter.only", 1, 0, employee(EmployeeRole.ADMIN));
        assertEquals(OptionResult.PENDING, option(manual, 0).getResult());
        match.setStatus(EventStatus.POSTPONED);
        assertRejected("result.error.status", 1, 0, reporter);
        match.setStatus(EventStatus.SCHEDULED);
        match.setStartTimeDate(LocalDateTime.now().plusHours(1));
        assertRejected("result.error.status", 1, 0, reporter);
    }

    @Test
    void cancelVoidsMarketsAndRefundsStake() {
        match.setStatus(EventStatus.POSTPONED);
        BettingMarket market = market(1L, "Match Winner", "Home", "Draw", "Away");
        Bet bet = bet("15.00", option(market, 0));
        openBets(bet);

        service.cancel(2L, reporter);

        assertEquals(EventStatus.CANCELLED, match.getStatus());
        assertEquals(OptionResult.VOID, option(market, 0).getResult());
        assertEquals(MarketStatus.SETTLED, market.getStatus());
        assertEquals(BetStatus.VOID, bet.getStatus());
        assertEquals(new BigDecimal("15.00"), bet.getCustomer().getBalance());
        assertThrows(BettingException.class, () -> service.cancel(2L, reporter));
        match.setStatus(EventStatus.FINISHED);
        assertThrows(BettingException.class, () -> service.cancel(2L, reporter));
    }

    private void assertRejected(String key, Integer home, Integer away, Employee by) {
        BettingException e = assertThrows(BettingException.class,
                () -> service.finish(2L, home, away, Map.of(), by));
        assertEquals(key, e.getMessage());
    }

    private void openBets(Bet... bets) {
        when(betRepository.findCustomerIdsByEventAndStatus(match, BetStatus.OPEN)).thenReturn(List.of(1L));
        when(betRepository.lockByEventAndStatus(match, BetStatus.OPEN)).thenReturn(List.of(bets));
    }

    private BettingMarket market(Long id, String name, String... options) {
        BettingMarket market = new BettingMarket(name, match, reporter);
        market.setMarketId(id);
        for (int i = 0; i < options.length; i++) {
            market.addOption(options[i], "2.00").setOptionId(id * 10 + i);
        }
        match.getMarkets().add(market);
        return market;
    }

    private static BetOption option(BettingMarket market, int index) {
        return market.getOptions().get(index);
    }

    private static Bet bet(String stake, BetOption option) {
        Customer customer = new Customer();
        customer.setBalance(new BigDecimal("0.00"));
        Bet bet = new Bet();
        bet.setStake(new BigDecimal(stake));
        bet.setCustomer(customer);
        bet.getSelections().add(new BetSelection(bet, option));
        return bet;
    }

    private static Employee employee(EmployeeRole role) {
        return new Employee(9, "user", "user@example.com", "x", LocalDate.of(1990, 1, 1), role);
    }
}
