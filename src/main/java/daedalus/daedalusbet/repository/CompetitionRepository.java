package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.Competition;
import daedalus.daedalusbet.model.Sport;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CompetitionRepository extends JpaRepository<Competition, Long> {

    boolean existsBySport(Sport sport);

    List<Competition> findAllByOrderBySportTopicIdAscNameAsc();
}
