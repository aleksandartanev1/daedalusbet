package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.BettingMarket;
import daedalus.daedalusbet.model.Event;
import daedalus.daedalusbet.model.MarketStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BettingMarketRepository extends JpaRepository<BettingMarket, Long> {

    @Modifying(flushAutomatically = true)
    @Query("update BettingMarket m set m.status = :newStatus where m.event = :event and m.status = :oldStatus")
    int changeStatusByEvent(@Param("event") Event event, @Param("oldStatus") MarketStatus oldStatus,
                            @Param("newStatus") MarketStatus newStatus);
}
