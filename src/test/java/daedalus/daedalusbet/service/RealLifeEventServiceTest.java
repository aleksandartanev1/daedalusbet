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

class RealLifeEventServiceTest {

    private final EventRepository eventRepository = mock(EventRepository.class);
    private final BetRepository betRepository = mock(BetRepository.class);
    private final CustomerRepository customerRepository = mock(CustomerRepository.class);
    private final TransactionRepository transactionRepository = mock(TransactionRepository.class);
    private final EventSettlementService settlementService = new EventSettlementService(
            mock(BetOptionRepository.class), betRepository, customerRepository,
            new EventCorrectionService(betRepository, eventRepository, transactionRepository));
    private final RealLifeEventService service = new RealLifeEventService(
            mock(RealLifeEventRepository.class), eventRepository, betRepository, settlementService);

    private final Employee reporter = employee(EmployeeRole.EVENT_REPORTER);
    private final RealLifeEvent event = new RealLifeEvent();
    private final BettingMarket market = new BettingMarket("Исход", event, reporter);
    private final BetOption yes = option(market, 9L, "Да", "1.70");
    private final BetOption no = option(market, 10L, "Не", "2.10");

    @BeforeEach
    void seed() {
        event.setEventId(6L);
        event.setStatus(EventStatus.LIVE);
        event.setStartTimeDate(LocalDateTime.now().minusDays(5));
        event.setClosesAt(LocalDateTime.now().minusDays(1));
        event.setResolutionDeadline(LocalDateTime.now().plusDays(1));
        event.setChatRoom(new ChatRoom(event, LocalDateTime.now()));
        market.setMarketId(4L);
        event.getMarkets().add(market);
        when(eventRepository.lockById(6L)).thenReturn(Optional.of(event));
    }

    @Test
    void resolvesEventAndSettlesOpenBets() {
        Bet winning = bet("25.00", yes);
        Bet losing = bet("50.00", no);
        openBets(winning, losing);

        service.resolve(6L, Map.of(4L, 9L), " Објавено во службен весник ", true, reporter);

        assertEquals(EventStatus.FINISHED, event.getStatus());
        assertSame(reporter, event.getResolvedBy());
        assertEquals("Објавено во службен весник", event.getOutcomeNote());
        assertEquals(OptionResult.WON, yes.getResult());
        assertEquals(OptionResult.LOST, no.getResult());
        assertEquals(MarketStatus.SETTLED, market.getStatus());
        assertEquals("closed", event.getChatRoom().getStatus());
        assertEquals(BetStatus.WON, winning.getStatus());
        assertEquals(new BigDecimal("42.50"), winning.getCustomer().getBalance());
        assertEquals(BetStatus.LOST, losing.getStatus());
        assertEquals(new BigDecimal("0.00"), losing.getCustomer().getBalance());
        verify(transactionRepository, times(1)).save(any());
    }

    @Test
    void combinedTicketWaitsForOtherSelections() {
        BettingMarket other = new BettingMarket("Друг", new RealLifeEvent(), reporter);
        Bet bet = bet("10.00", yes, option(other, 20L, "Да", "2.00"));
        openBets(bet);

        service.resolve(6L, Map.of(4L, 9L), "Потврдено", true, reporter);

        assertEquals(BetStatus.OPEN, bet.getStatus());
        verify(transactionRepository, never()).save(any());
    }

    @Test
    void cancelRefundsSingleAndCountsVoidLegAsOne() {
        BettingMarket other = new BettingMarket("Друг", new RealLifeEvent(), reporter);
        BetOption won = option(other, 20L, "Да", "2.00");
        won.setResult(OptionResult.WON);
        Bet single = bet("25.00", yes);
        Bet combined = bet("10.00", no, won);
        openBets(single, combined);

        service.cancel(6L, "Гласањето е одложено", reporter);

        assertEquals(EventStatus.CANCELLED, event.getStatus());
        assertTrue(event.getDescription().contains("Гласањето е одложено"));
        assertEquals(OptionResult.VOID, yes.getResult());
        assertEquals(MarketStatus.SETTLED, market.getStatus());
        assertEquals(BetStatus.VOID, single.getStatus());
        assertEquals(new BigDecimal("25.00"), single.getCustomer().getBalance());
        assertEquals(BetStatus.WON, combined.getStatus());
        assertEquals(new BigDecimal("20.00"), combined.getCustomer().getBalance());
    }

    @Test
    void rejectsInvalidResolution() {
        assertRejected("dispute.error.outcome.markets", Map.of(), "Белешка", true, reporter);
        assertRejected("dispute.error.outcome.option", Map.of(4L, 999L), "Белешка", true, reporter);
        assertRejected("dispute.error.outcome", Map.of(4L, 9L), " ", true, reporter);
        assertRejected("event.error.source", Map.of(4L, 9L), "Белешка", false, reporter);
        assertRejected("error.event.reporter.only", Map.of(4L, 9L), "Белешка", true,
                employee(EmployeeRole.ODDS_MANAGER));

        event.setClosesAt(LocalDateTime.now().plusHours(1));
        assertRejected("event.error.resolve.period", Map.of(4L, 9L), "Белешка", true, reporter);
        event.setClosesAt(LocalDateTime.now().minusDays(3));
        event.setResolutionDeadline(LocalDateTime.now().minusDays(2));
        assertRejected("event.error.resolve.period", Map.of(4L, 9L), "Белешка", true, reporter);
    }

    @Test
    void closedEventCannotBeResolvedOrCancelled() {
        event.setStatus(EventStatus.CANCELLED);
        assertThrows(BettingException.class,
                () -> service.resolve(6L, Map.of(4L, 9L), "Белешка", true, reporter));
        assertThrows(BettingException.class, () -> service.cancel(6L, "Причина", reporter));
    }

    @Test
    void cannotCancelEventWithResults() {
        yes.setResult(OptionResult.WON);
        assertThrows(BettingException.class, () -> service.cancel(6L, "Причина", reporter));
        assertEquals(EventStatus.LIVE, event.getStatus());
    }

    private void assertRejected(String key, Map<Long, Long> winners, String note, boolean confirmed, Employee by) {
        BettingException e = assertThrows(BettingException.class,
                () -> service.resolve(6L, winners, note, confirmed, by));
        assertEquals(key, e.getMessage());
        assertEquals(EventStatus.LIVE, event.getStatus());
        assertEquals(OptionResult.PENDING, yes.getResult());
    }

    private void openBets(Bet... bets) {
        when(betRepository.findCustomerIdsByEventAndStatus(event, BetStatus.OPEN)).thenReturn(List.of(1L));
        when(betRepository.lockByEventAndStatus(event, BetStatus.OPEN)).thenReturn(List.of(bets));
    }

    private static Bet bet(String stake, BetOption... options) {
        Customer customer = new Customer();
        customer.setBalance(new BigDecimal("0.00"));
        Bet bet = new Bet();
        bet.setStake(new BigDecimal(stake));
        bet.setCustomer(customer);
        for (BetOption option : options) {
            bet.getSelections().add(new BetSelection(bet, option));
        }
        return bet;
    }

    private static BetOption option(BettingMarket market, Long id, String name, String odds) {
        BetOption option = new BetOption(name, new BigDecimal(odds), market);
        option.setOptionId(id);
        market.getOptions().add(option);
        return option;
    }

    private static Employee employee(EmployeeRole role) {
        return new Employee(9, "user", "user@example.com", "x", LocalDate.of(1990, 1, 1), role);
    }
}
