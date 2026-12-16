package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.Club;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ClubRepository extends JpaRepository<Club, Long> {

    List<Club> findAllByOrderByCountryAscNameAsc();

    boolean existsByNameIgnoreCaseAndCountryIgnoreCase(String name, String country);
}
