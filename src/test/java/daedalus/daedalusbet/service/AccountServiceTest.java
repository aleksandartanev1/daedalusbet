package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.BetStatus;
import daedalus.daedalusbet.model.Customer;
import daedalus.daedalusbet.model.TransactionType;
import daedalus.daedalusbet.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class AccountServiceTest {

    @Autowired
    AccountService accountService;
    @Autowired
    CustomerRepository customerRepository;

    private Customer petar;

    @BeforeEach
    void loadCustomer() {
        petar = customerRepository.findByUsername("petar_k").orElseThrow();
    }

    @Test
    void dashboardShowsBetsByStatus() {
        List<ReportRows.BetsByStatus> rows = accountService.betsByStatus(petar);
        assertEquals(2, rows.size());
        assertTrue(rows.contains(new ReportRows.BetsByStatus(BetStatus.WON, 1, new BigDecimal("20.00"))));
        assertTrue(rows.contains(new ReportRows.BetsByStatus(BetStatus.OPEN, 1, new BigDecimal("25.00"))));
    }

    @Test
    void ticketDetailsBelongOnlyToOwner() {
        var bet = accountService.bet(1L, petar);
        assertEquals(1, bet.getSelections().size());
        assertEquals(List.of(TransactionType.BET_STAKE, TransactionType.BET_PAYOUT),
                accountService.betTransactions(bet).stream().map(t -> t.getType()).toList());
        assertThrows(BettingException.class, () -> accountService.bet(2L, petar));
    }

    @Test
    void exportsTransactionsForPeriodAsCsv() {
        String csv = accountService.transactionsCsv(petar, LocalDate.of(2026, 10, 1), LocalDate.of(2026, 12, 31));
        assertEquals("""
                transaction_id,made_at,type,amount,bet_id
                1,2026-10-20 12:00:00,deposit,100.00,
                6,2026-11-01 18:00:00,bet_stake,20.00,1
                10,2026-11-02 19:00:00,bet_payout,42.00,1
                9,2026-12-08 10:00:00,bet_stake,25.00,4
                """, csv);
    }

    @Test
    void statisticsForPeriod() {
        PeriodStats stats = accountService.stats(petar, LocalDate.of(2026, 11, 1), LocalDate.of(2026, 12, 31));
        assertEquals(2, stats.tickets());
        assertEquals(1, stats.won());
        assertEquals(1, stats.open());
        assertEquals(0, stats.lost());
        assertEquals(0, new BigDecimal("45.00").compareTo(stats.totalStake()));
        assertEquals(new BigDecimal("100.00"), stats.successPercent());
        assertEquals(List.of(
                        new ReportRows.TransactionsByType(TransactionType.BET_PAYOUT, 1, new BigDecimal("42.00")),
                        new ReportRows.TransactionsByType(TransactionType.BET_STAKE, 2, new BigDecimal("45.00"))),
                stats.transactions());
    }

    @Test
    void noSuccessPercentWithoutSettledTickets() {
        PeriodStats stats = accountService.stats(petar, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        assertEquals(1, stats.tickets());
        assertNull(stats.successPercent());
    }

    @Test
    void rejectsInvalidPeriod() {
        assertThrows(BettingException.class,
                () -> accountService.stats(petar, LocalDate.of(2026, 12, 31), LocalDate.of(2026, 11, 1)));
    }
}
