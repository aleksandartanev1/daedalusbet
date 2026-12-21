package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.BetOptionRepository;
import daedalus.daedalusbet.repository.BetRepository;
import daedalus.daedalusbet.repository.BettingMarketRepository;
import daedalus.daedalusbet.repository.EventRepository;
import daedalus.daedalusbet.repository.TransactionRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class MarketManagementServiceTest {

    private final BettingMarketRepository marketRepository = mock(BettingMarketRepository.class);
    private final BetOptionRepository optionRepository = mock(BetOptionRepository.class);
    private final BetRepository betRepository = mock(BetRepository.class);
    private final TransactionRepository transactionRepository = mock(TransactionRepository.class);
    private final EventCorrectionService correctionService = new EventCorrectionService(
            betRepository, mock(EventRepository.class), transactionRepository);
    private final MarketManagementService service = new MarketManagementService(
            marketRepository, optionRepository, betRepository, correctionService);

    private final Employee manager = new Employee(1, "odds", "odds@example.com", "x",
            LocalDate.of(1990, 1, 1), EmployeeRole.ODDS_MANAGER);

    @Test
    void updatingOddsDoesNotChangeOddsOnExistingTickets() {
        BettingMarket market = market(1L, MarketStatus.OPEN);
        BetOption home = option(market, 10L, "1", "1.85");
        BetOption draw = option(market, 11L, "X", "3.40");
        Bet bet = bet("5.00", new Customer(), new BetSelection(null, home));
        BetSelection ticketSelection = bet.getSelections().get(0);

        service.updateOdds(1L, Map.of(10L, new BigDecimal("2.10"), 11L, new BigDecimal("3.00")), manager);

        assertEquals(new BigDecimal("2.10"), home.getOdds());
        assertEquals(new BigDecimal("3.00"), draw.getOdds());
        assertEquals(new BigDecimal("1.85"), ticketSelection.getOddsAtPlacement());
    }

    @Test
    void rejectsOddsBelowMinimumOrWithTooManyDecimals() {
        BettingMarket market = market(1L, MarketStatus.OPEN);
        BetOption a = option(market, 10L, "Да", "1.85");
        BetOption b = option(market, 11L, "Не", "1.95");

        assertThrows(BettingException.class,
                () -> service.updateOdds(1L, Map.of(10L, new BigDecimal("1.00"), 11L, new BigDecimal("2.00")), manager));
        assertThrows(BettingException.class,
                () -> service.updateOdds(1L, Map.of(10L, new BigDecimal("2.001"), 11L, new BigDecimal("2.00")), manager));
        assertThrows(BettingException.class,
                () -> service.updateOdds(1L, Map.of(10L, new BigDecimal("2.00")), manager));
        assertEquals(new BigDecimal("1.85"), a.getOdds());
        assertEquals(new BigDecimal("1.95"), b.getOdds());
    }

    @Test
    void suspendsAndReopensMarket() {
        BettingMarket market = market(1L, MarketStatus.OPEN);
        option(market, 10L, "Да", "1.85");

        service.suspend(1L, manager);
        assertEquals(MarketStatus.SUSPENDED, market.getStatus());
        assertThrows(BettingException.class, () -> service.suspend(1L, manager));

        service.reopen(1L, manager);
        assertEquals(MarketStatus.OPEN, market.getStatus());
        assertThrows(BettingException.class, () -> service.reopen(1L, manager));
    }

    @Test
    void cannotReopenWhenEventAlreadyStarted() {
        BettingMarket market = market(1L, MarketStatus.SUSPENDED);
        option(market, 10L, "Да", "1.85");
        market.getEvent().setStartTimeDate(LocalDateTime.now().minusMinutes(5));

        assertThrows(BettingException.class, () -> service.reopen(1L, manager));
        assertEquals(MarketStatus.SUSPENDED, market.getStatus());
    }

    @Test
    void canReopenMarketOfRealLifeEventThatHasNotOpenedYet() {
        RealLifeEvent event = new RealLifeEvent();
        event.setStatus(EventStatus.SCHEDULED);
        event.setStartTimeDate(LocalDateTime.now().plusDays(1));
        event.setClosesAt(LocalDateTime.now().plusDays(5));
        BettingMarket market = new BettingMarket("Исход", event, manager);
        market.setMarketId(7L);
        market.setStatus(MarketStatus.SUSPENDED);
        option(market, 70L, "Да", "1.85");
        when(marketRepository.findById(7L)).thenReturn(Optional.of(market));

        service.reopen(7L, manager);

        assertEquals(MarketStatus.OPEN, market.getStatus());
    }

    @Test
    void voidRefundsSingleSelectionTicket() {
        BettingMarket market = market(1L, MarketStatus.OPEN);
        BetOption option = option(market, 10L, "Да", "2.00");
        Customer customer = customer("0.00");
        Bet bet = bet("5.00", customer, new BetSelection(null, option));
        when(betRepository.findByMarket(market)).thenReturn(List.of(bet));

        int count = service.voidMarket(1L, manager);

        assertEquals(1, count);
        assertEquals(MarketStatus.SETTLED, market.getStatus());
        assertEquals(OptionResult.VOID, option.getResult());
        assertEquals(BetStatus.VOID, bet.getStatus());
        assertEquals(new BigDecimal("5.00"), customer.getBalance());
        verify(transactionRepository).save(argThat(t -> t.getType() == TransactionType.REFUND
                && t.getAmount().compareTo(new BigDecimal("5.00")) == 0));
    }

    @Test
    void voidedLegOfCombinedTicketCountsWithOddsOne() {
        BettingMarket market = market(1L, MarketStatus.OPEN);
        BetOption voided = option(market, 10L, "Да", "1.50");
        BettingMarket other = market(2L, MarketStatus.SETTLED);
        BetOption won = option(other, 20L, "Да", "2.00");
        won.setResult(OptionResult.WON);
        Customer customer = customer("0.00");
        Bet bet = bet("5.00", customer, new BetSelection(null, voided), new BetSelection(null, won));
        when(betRepository.findByMarket(market)).thenReturn(List.of(bet));

        service.voidMarket(1L, manager);

        assertEquals(BetStatus.WON, bet.getStatus());
        assertEquals(new BigDecimal("10.00"), customer.getBalance());
    }

    @Test
    void cannotVoidSettledMarketOrActAsNonManager() {
        BettingMarket settled = market(1L, MarketStatus.SETTLED);
        option(settled, 10L, "Да", "1.85");
        assertThrows(BettingException.class, () -> service.voidMarket(1L, manager));

        Employee reporter = new Employee(2, "rep", "rep@example.com", "x",
                LocalDate.of(1990, 1, 1), EmployeeRole.EVENT_REPORTER);
        BettingMarket open = market(3L, MarketStatus.OPEN);
        option(open, 30L, "Да", "1.85");
        assertThrows(BettingException.class, () -> service.suspend(3L, reporter));
        assertEquals(MarketStatus.OPEN, open.getStatus());
    }

    private BettingMarket market(long id, MarketStatus status) {
        Match match = new Match();
        match.setStatus(EventStatus.SCHEDULED);
        match.setStartTimeDate(LocalDateTime.now().plusDays(1));
        BettingMarket market = new BettingMarket("Конечен исход", match, manager);
        market.setMarketId(id);
        market.setStatus(status);
        when(marketRepository.findById(id)).thenReturn(Optional.of(market));
        return market;
    }

    private BetOption option(BettingMarket market, long id, String name, String odds) {
        BetOption option = new BetOption(name, new BigDecimal(odds), market);
        option.setOptionId(id);
        market.getOptions().add(option);
        return option;
    }

    private Customer customer(String balance) {
        Customer customer = new Customer();
        customer.setBalance(new BigDecimal(balance));
        return customer;
    }

    private Bet bet(String stake, Customer customer, BetSelection... selections) {
        Bet bet = new Bet();
        bet.setStake(new BigDecimal(stake));
        bet.setCustomer(customer);
        for (BetSelection selection : selections) {
            selection.setBet(bet);
            bet.getSelections().add(selection);
        }
        return bet;
    }
}
