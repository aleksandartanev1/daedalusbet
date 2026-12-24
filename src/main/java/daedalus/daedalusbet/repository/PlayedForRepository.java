package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.Club;
import daedalus.daedalusbet.model.PlayedFor;
import daedalus.daedalusbet.model.PlayedForId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

public interface PlayedForRepository extends JpaRepository<PlayedFor, PlayedForId> {

    List<PlayedFor> findByClubAndEndDateIsNullOrderByPlayerLastName(Club club);

    List<PlayedFor> findByClub(Club club);

    @Query("""
            select p from PlayedFor p
            where p.club in :clubs and p.startDate <= :day and (p.endDate is null or p.endDate > :day)
            order by p.player.lastName
            """)
    List<PlayedFor> findSquads(@Param("clubs") Collection<Club> clubs, @Param("day") LocalDate day);
}
