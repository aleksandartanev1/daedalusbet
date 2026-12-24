package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.BetOption;
import daedalus.daedalusbet.model.Event;
import daedalus.daedalusbet.model.MarketStatus;
import daedalus.daedalusbet.model.OptionResult;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface BetOptionRepository extends JpaRepository<BetOption, Long> {

    List<BetOption> findByMarketEventEventIdAndMarketStatusAndResultOrderByMarketMarketIdAscOptionIdAsc(
            Long eventId, MarketStatus marketStatus, OptionResult result);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<BetOption> findByOptionIdInOrderByOptionId(Collection<Long> optionIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from BetOption o where o.market.event = :event order by o.optionId")
    List<BetOption> lockByEvent(@Param("event") Event event);
}
