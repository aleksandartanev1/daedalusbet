package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.Customer;
import daedalus.daedalusbet.model.Bet;
import daedalus.daedalusbet.model.Transaction;
import daedalus.daedalusbet.model.TransactionType;
import daedalus.daedalusbet.service.LeaderboardRow;
import daedalus.daedalusbet.service.ReportRows;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    List<Transaction> findByCustomerOrderByTimestampDesc(Customer customer);

    List<Transaction> findByCustomerOrderByTimestampDescTransactionIdDesc(Customer customer);

    List<Transaction> findByBetOrderByTimestamp(Bet bet);

    @Query("""
            select t from Transaction t
            where t.customer = :customer and t.timestamp >= :from and t.timestamp < :to
            order by t.timestamp, t.transactionId
            """)
    List<Transaction> findInPeriod(@Param("customer") Customer customer,
                                   @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("""
            select new daedalus.daedalusbet.service.ReportRows$TransactionsByType(t.type, count(t), sum(t.amount))
            from Transaction t
            where t.customer = :customer and t.timestamp >= :from and t.timestamp < :to
            group by t.type
            order by t.type
            """)
    List<ReportRows.TransactionsByType> transactionsByType(@Param("customer") Customer customer,
                                                           @Param("from") LocalDateTime from,
                                                           @Param("to") LocalDateTime to);

    @Query("""
            select coalesce(sum(t.amount), 0) from Transaction t
            where t.customer = :customer and t.type = :type and t.timestamp >= :since
            """)
    BigDecimal sumAmount(Customer customer, TransactionType type, LocalDateTime since);

    @Query("select sum(t.amount) from Transaction t where t.bet = :bet and t.type = :type")
    BigDecimal sumAmountByBetAndType(@Param("bet") Bet bet, @Param("type") TransactionType type);

    @Query("""
            select new daedalus.daedalusbet.service.LeaderboardRow(
                c.username,
                sum(case when t.type = daedalus.daedalusbet.model.TransactionType.BET_PAYOUT then t.amount else -t.amount end),
                sum(case when t.type = daedalus.daedalusbet.model.TransactionType.BET_STAKE then 1 else 0 end),
                sum(case when t.type = daedalus.daedalusbet.model.TransactionType.BET_STAKE then t.amount else 0 end))
            from Transaction t join t.customer c
            where t.type in (daedalus.daedalusbet.model.TransactionType.BET_STAKE,
                             daedalus.daedalusbet.model.TransactionType.BET_PAYOUT)
              and t.timestamp >= :from and t.timestamp < :to
            group by c.userId, c.username
            order by 2 desc
            """)
    List<LeaderboardRow> leaderboard(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select min(t.timestamp) from Transaction t")
    LocalDateTime firstTimestamp();

    boolean existsByCustomerAndTypeAndTimestampGreaterThanEqual(Customer customer, TransactionType type, LocalDateTime since);

    @Query("""
            select new daedalus.daedalusbet.service.ReportRows$TransactionsByType(t.type, count(t), sum(t.amount))
            from Transaction t
            where t.timestamp >= :from and t.timestamp < :to
            group by t.type
            order by t.type
            """)
    List<ReportRows.TransactionsByType> transactionsByType(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
