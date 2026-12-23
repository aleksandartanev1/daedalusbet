package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.Club;
import daedalus.daedalusbet.model.Match;
import daedalus.daedalusbet.model.Performs;
import daedalus.daedalusbet.model.PerformsId;
import daedalus.daedalusbet.model.Player;
import daedalus.daedalusbet.model.Season;
import daedalus.daedalusbet.service.StatsRows;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PerformsRepository extends JpaRepository<Performs, PerformsId> {

    @Query("""
            select p from Performs p
            join fetch p.club
            join fetch p.player pl
            left join fetch pl.positions
            where p.match = :match
            order by p.started desc, p.minutes desc, pl.lastName
            """)
    List<Performs> findByMatch(@Param("match") Match match);

    @Query("""
            select coalesce(sum(p.goals), 0) from Performs p
            where p.match = :match and p.club = :club and p.player <> :player
            """)
    int goalsOfOthers(@Param("match") Match match, @Param("club") Club club, @Param("player") Player player);

    @Query("""
            select new daedalus.daedalusbet.service.StatsRows$PlayerSeason(
                pl, p.club, count(p), sum(p.minutes), sum(p.goals), sum(p.assists), sum(p.yellowCards),
                sum(case when p.redCard = true then 1 else 0 end))
            from Performs p join p.player pl
            where p.match.season = :season
            group by pl, p.club
            order by sum(p.goals) desc, sum(p.assists) desc, sum(p.minutes) desc
            """)
    List<StatsRows.PlayerSeason> playerTotals(@Param("season") Season season);

    @Query("""
            select new daedalus.daedalusbet.service.StatsRows$ClubSeason(
                p.club, count(distinct p.match), sum(p.goals), sum(p.assists), sum(p.yellowCards),
                sum(case when p.redCard = true then 1 else 0 end))
            from Performs p
            where p.match.season = :season
            group by p.club
            order by sum(p.goals) desc
            """)
    List<StatsRows.ClubSeason> clubTotals(@Param("season") Season season);
}
