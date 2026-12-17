package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.BetRepository;
import daedalus.daedalusbet.repository.EventRepository;
import daedalus.daedalusbet.repository.TransactionRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EventCorrectionServiceTest {

    private final BetRepository betRepository = mock(BetRepository.class);
    private final EventRepository eventRepository = mock(EventRepository.class);
    private final TransactionRepository transactionRepository = mock(TransactionRepository.class);
    private final EventCorrectionService service = new EventCorrectionService(betRepository, eventRepository,
            transactionRepository);

    @Test
    void correctsResultAndResettlesWinningBet() {
        Employee admin = admin();
        Customer customer = new Customer();
        customer.setBalance(new BigDecimal("10.00"));
        RealLifeEvent event = resolvedEvent(admin);
        when(eventRepository.lockById(1L)).thenReturn(Optional.of(event));
        BettingMarket market = market(event, 5L);
        BetOption winner = option(market, 9L, "Yes", "2.50");
        BetOption loser = option(market, 10L, "No", "1.50");
        market.setOptions(List.of(winner, loser));
        event.setMarkets(List.of(market));
        Bet bet = new Bet();
        bet.setStake(new BigDecimal("4.00"));
        bet.setCustomer(customer);
        bet.setSelections(List.of(new BetSelection(bet, winner)));
        when(betRepository.findByEvent(event)).thenReturn(List.of(bet));
        when(transactionRepository.sumAmountByBetAndType(bet, TransactionType.BET_PAYOUT)).thenReturn(null);
        when(transactionRepository.sumAmountByBetAndType(bet, TransactionType.REFUND)).thenReturn(null);

        service.correctAndResettle(event, Map.of(5L, 9L), "Verified source", admin);

        assertEquals(OptionResult.WON, winner.getResult());
        assertEquals(OptionResult.LOST, loser.getResult());
        assertEquals(MarketStatus.SETTLED, market.getStatus());
        assertEquals(BetStatus.WON, bet.getStatus());
        assertEquals(new BigDecimal("20.00"), customer.getBalance());
        verify(transactionRepository).save(argThat(t -> t.getType() == TransactionType.BET_PAYOUT
                && t.getAmount().compareTo(new BigDecimal("10.00")) == 0));
    }

    @Test
    void invalidOutcomeCannotPartiallyChangeEvent() {
        Employee admin = admin();
        RealLifeEvent event = resolvedEvent(admin);
        when(eventRepository.lockById(1L)).thenReturn(Optional.of(event));
        BettingMarket market = market(event, 5L);
        BetOption option = option(market, 9L, "Yes", "2.00");
        market.setOptions(List.of(option));
        BettingMarket secondMarket = market(event, 6L);
        BetOption secondOption = option(secondMarket, 11L, "Yes", "2.00");
        secondMarket.setOptions(List.of(secondOption));
        event.setMarkets(List.of(market, secondMarket));

        assertThrows(BettingException.class,
                () -> service.correctAndResettle(event, Map.of(5L, 9L, 6L, 999L), "Verified source", admin));
        assertEquals(OptionResult.PENDING, option.getResult());
        assertEquals(OptionResult.PENDING, secondOption.getResult());
        verifyNoInteractions(betRepository);
    }

    private static Employee admin() {
        Employee admin = new Employee();
        admin.setRole(EmployeeRole.ADMIN);
        return admin;
    }

    private static RealLifeEvent resolvedEvent(Employee admin) {
        RealLifeEvent event = new RealLifeEvent();
        event.setEventId(1L);
        event.setStatus(EventStatus.FINISHED);
        event.setResolvedBy(admin);
        event.setResolvedAt(LocalDateTime.now().minusDays(1));
        return event;
    }

    private static BettingMarket market(RealLifeEvent event, long id) {
        BettingMarket market = new BettingMarket();
        market.setMarketId(id);
        market.setEvent(event);
        return market;
    }

    private static BetOption option(BettingMarket market, long id, String name, String odds) {
        BetOption option = new BetOption(name, new BigDecimal(odds), market);
        option.setOptionId(id);
        return option;
    }
}
