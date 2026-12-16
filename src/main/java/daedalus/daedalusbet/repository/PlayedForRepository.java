package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.Club;
import daedalus.daedalusbet.model.PlayedFor;
import daedalus.daedalusbet.model.PlayedForId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlayedForRepository extends JpaRepository<PlayedFor, PlayedForId> {

    List<PlayedFor> findByClubAndEndDateIsNullOrderByPlayerLastName(Club club);

    List<PlayedFor> findByClub(Club club);
}
