package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.BetOption;
import daedalus.daedalusbet.model.MarketStatus;
import daedalus.daedalusbet.model.OptionResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BetOptionRepository extends JpaRepository<BetOption, Long> {

    List<BetOption> findByMarketEventEventIdAndMarketStatusAndResultOrderByMarketMarketIdAscOptionIdAsc(
            Long eventId, MarketStatus marketStatus, OptionResult result);
}
