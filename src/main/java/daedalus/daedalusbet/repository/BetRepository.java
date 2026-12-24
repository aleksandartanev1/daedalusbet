package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.Bet;
import daedalus.daedalusbet.model.BettingMarket;
import daedalus.daedalusbet.model.BetStatus;
import daedalus.daedalusbet.model.Customer;
import daedalus.daedalusbet.model.Event;
import daedalus.daedalusbet.service.ReportRows;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface BetRepository extends JpaRepository<Bet, Long> {

    List<Bet> findByCustomerOrderByTimePlacedDesc(Customer customer);

    List<Bet> findByStatus(BetStatus status);

    Optional<Bet> findByBetIdAndCustomer(Long betId, Customer customer);

    @Query("""
            select new daedalus.daedalusbet.service.ReportRows$BetsByStatus(b.status, count(b), sum(b.stake))
            from Bet b
            where b.customer = :customer
            group by b.status
            order by b.status
            """)
    List<ReportRows.BetsByStatus> betsByStatus(@Param("customer") Customer customer);

    @Query("""
            select new daedalus.daedalusbet.service.ReportRows$BetsByStatus(b.status, count(b), sum(b.stake))
            from Bet b
            where b.customer = :customer and b.timePlaced >= :from and b.timePlaced < :to
            group by b.status
            """)
    List<ReportRows.BetsByStatus> betsByStatus(@Param("customer") Customer customer,
                                               @Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("select count(s) > 0 from BetSelection s where s.option.market.event = :event")
    boolean existsSelectionOnEvent(@Param("event") Event event);

    @Query("select count(s) > 0 from BetSelection s where s.option.market.event = :event and s.bet.customer = :customer")
    boolean existsSelectionOnEventAndCustomer(@Param("event") Event event, @Param("customer") Customer customer);

    @Query("select distinct b from Bet b join b.selections s where s.option.market.event = :event")
    List<Bet> findByEvent(@Param("event") Event event);

    @Query("select distinct b from Bet b join b.selections s where s.option.market = :market")
    List<Bet> findByMarket(@Param("market") BettingMarket market);

    @Query("""
            select distinct s.bet.customer.userId from BetSelection s
            where s.option.market.event = :event and s.bet.status = :status
            """)
    List<Long> findCustomerIdsByEventAndStatus(@Param("event") Event event, @Param("status") BetStatus status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select b from Bet b
            where b.status = :status
              and exists (select s.selectionId from BetSelection s where s.bet = b and s.option.market.event = :event)
            order by b.betId
            """)
    List<Bet> lockByEventAndStatus(@Param("event") Event event, @Param("status") BetStatus status);

    @Query("""
            select new daedalus.daedalusbet.service.ReportRows$EventPopularity(e, count(distinct b), sum(b.stake))
            from BetSelection s join s.bet b join s.option.market.event e
            where b.timePlaced >= :from and b.timePlaced < :to
            group by e
            order by count(distinct b) desc, sum(b.stake) desc
            """)
    List<ReportRows.EventPopularity> popularEvents(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("""
            select new daedalus.daedalusbet.service.ReportRows$BetsByStatus(b.status, count(b), sum(b.stake))
            from Bet b
            where b.timePlaced >= :from and b.timePlaced < :to
            group by b.status
            order by count(b) desc
            """)
    List<ReportRows.BetsByStatus> betsByStatus(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("""
            select new daedalus.daedalusbet.service.ReportRows$MarketResult(m, count(s),
                   sum(case when o.result = daedalus.daedalusbet.model.OptionResult.WON and s.selectionId is not null then 1 else 0 end))
            from BettingMarket m join m.options o left join BetSelection s on s.option = o
            where m.status = daedalus.daedalusbet.model.MarketStatus.SETTLED
              and m.event.startTimeDate >= :from and m.event.startTimeDate < :to
            group by m
            order by count(s) desc
            """)
    List<ReportRows.MarketResult> marketResults(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
