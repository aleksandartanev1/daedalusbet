package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.Competition;
import daedalus.daedalusbet.model.Season;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SeasonRepository extends JpaRepository<Season, Long> {

    boolean existsByCompetition(Competition competition);

    boolean existsByCompetitionAndNameIgnoreCase(Competition competition, String name);

    List<Season> findAllByOrderByCompetitionCompetitionIdAscStartDateDesc();
}
