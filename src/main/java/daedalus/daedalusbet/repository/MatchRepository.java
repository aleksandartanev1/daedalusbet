package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.Club;
import daedalus.daedalusbet.model.EventStatus;
import daedalus.daedalusbet.model.Match;
import daedalus.daedalusbet.model.Season;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface MatchRepository extends JpaRepository<Match, Long> {

    @EntityGraph(attributePaths = {"chatRoom", "homeClub", "awayClub", "season.competition.sport"})
    List<Match> findByStatusInOrderByStartTimeDate(Collection<EventStatus> statuses);

    @EntityGraph(attributePaths = {"chatRoom", "homeClub", "awayClub", "season.competition.sport"})
    List<Match> findByStatusOrderByStartTimeDateDesc(EventStatus status);

    @EntityGraph(attributePaths = {"chatRoom", "homeClub", "awayClub", "season.competition.sport"})
    List<Match> findByStartTimeDateGreaterThanEqualAndStartTimeDateLessThanOrderByStartTimeDate(
            LocalDateTime from, LocalDateTime to);

    @EntityGraph(attributePaths = {"chatRoom", "homeClub", "awayClub", "season.competition.sport"})
    List<Match> findByStatusAndStartTimeDateGreaterThanEqualAndStartTimeDateLessThanOrderByStartTimeDate(
            EventStatus status, LocalDateTime from, LocalDateTime to);

    @EntityGraph(attributePaths = {"chatRoom", "homeClub", "awayClub", "season.competition.sport"})
    @Query("""
            select m from Match m
            where m.status in :statuses
              and (:sportId is null or m.season.competition.sport.topicId = :sportId)
              and (:competitionId is null or m.season.competition.competitionId = :competitionId)
            order by m.startTimeDate
            """)
    List<Match> search(Long sportId, Long competitionId, Collection<EventStatus> statuses);

    boolean existsBySeason(Season season);

    boolean existsByHomeClubOrAwayClub(Club home, Club away);

    @Query("select count(m) > 0 from Match m where m.season = :season and (m.homeClub = :club or m.awayClub = :club)")
    boolean clubPlaysInSeason(@Param("season") Season season, @Param("club") Club club);
}
