package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.Player;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlayerRepository extends JpaRepository<Player, Long> {

    List<Player> findAllByOrderByLastNameAscFirstNameAsc();
}
