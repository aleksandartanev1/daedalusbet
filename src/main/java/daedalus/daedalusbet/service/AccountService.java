package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.BetRepository;
import daedalus.daedalusbet.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccountService {

    private static final DateTimeFormatter CSV_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final BetRepository betRepository;
    private final TransactionRepository transactionRepository;

    public List<ReportRows.BetsByStatus> betsByStatus(Customer customer) {
        return betRepository.betsByStatus(customer);
    }

    public List<Bet> bets(Customer customer) {
        return betRepository.findByCustomerOrderByTimePlacedDesc(customer);
    }

    public Bet bet(Long betId, Customer customer) {
        return betRepository.findByBetIdAndCustomer(betId, customer)
                .orElseThrow(() -> new BettingException("account.error.bet.missing"));
    }

    public List<Transaction> betTransactions(Bet bet) {
        return transactionRepository.findByBetOrderByTimestamp(bet);
    }

    public List<Transaction> transactions(Customer customer) {
        return transactionRepository.findByCustomerOrderByTimestampDescTransactionIdDesc(customer);
    }

    public String transactionsCsv(Customer customer, LocalDate from, LocalDate to) {
        checkPeriod(from, to);
        StringBuilder csv = new StringBuilder("transaction_id,made_at,type,amount,bet_id\n");
        for (Transaction t : transactionRepository.findInPeriod(customer, start(from), end(to))) {
            csv.append(t.getTransactionId()).append(',')
                    .append(t.getTimestamp().format(CSV_TIME)).append(',')
                    .append(t.getType().name().toLowerCase()).append(',')
                    .append(t.getAmount()).append(',')
                    .append(t.getBet() == null ? "" : t.getBet().getBetId()).append('\n');
        }
        return csv.toString();
    }

    public PeriodStats stats(Customer customer, LocalDate from, LocalDate to) {
        checkPeriod(from, to);
        long tickets = 0;
        long won = 0;
        long lost = 0;
        long open = 0;
        long voided = 0;
        long cashedOut = 0;
        BigDecimal totalStake = BigDecimal.ZERO;
        for (ReportRows.BetsByStatus row : betRepository.betsByStatus(customer, start(from), end(to))) {
            tickets += row.count();
            totalStake = totalStake.add(row.staked());
            switch (row.status()) {
                case WON -> won = row.count();
                case LOST -> lost = row.count();
                case OPEN -> open = row.count();
                case VOID -> voided = row.count();
                case CASHED_OUT -> cashedOut = row.count();
            }
        }
        BigDecimal successPercent = won + lost == 0 ? null
                : BigDecimal.valueOf(won * 100).divide(BigDecimal.valueOf(won + lost), 2, RoundingMode.HALF_UP);
        return new PeriodStats(tickets, won, lost, open, voided, cashedOut, totalStake, successPercent,
                transactionRepository.transactionsByType(customer, start(from), end(to)));
    }

    private static void checkPeriod(LocalDate from, LocalDate to) {
        if (from == null || to == null || to.isBefore(from)) {
            throw new BettingException("account.error.period");
        }
    }

    private static LocalDateTime start(LocalDate from) {
        return from.atStartOfDay();
    }

    private static LocalDateTime end(LocalDate to) {
        return to.plusDays(1).atStartOfDay();
    }
}
