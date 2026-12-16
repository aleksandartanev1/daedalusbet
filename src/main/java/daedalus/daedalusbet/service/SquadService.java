package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class SquadService {

    private static final int MIN_PLAYER_AGE = 14;

    private final ClubRepository clubRepository;
    private final PlayerRepository playerRepository;
    private final PlayedForRepository playedForRepository;
    private final SeasonRepository seasonRepository;
    private final MatchRepository matchRepository;

    @Transactional
    public Club addClub(String name, String country, String stadium, String logo) {
        String cleanName = required(name, 100);
        String cleanCountry = required(country, 60);
        String cleanLogo = optional(logo);
        if (cleanLogo != null && !cleanLogo.matches("^https?://.+")) {
            throw new BettingException("squad.error.logo");
        }
        if (clubRepository.existsByNameIgnoreCaseAndCountryIgnoreCase(cleanName, cleanCountry)) {
            throw new BettingException("squad.error.club.exists", cleanName);
        }
        return clubRepository.save(new Club(cleanName, optional(stadium), cleanLogo, cleanCountry));
    }

    @Transactional
    public void deleteClub(Long clubId) {
        Club club = club(clubId);
        if (matchRepository.existsByHomeClubOrAwayClub(club, club)) {
            throw new BettingException("squad.error.club.used");
        }
        List<PlayedFor> memberships = playedForRepository.findByClub(club);
        memberships.forEach(m -> m.getPlayer().getMemberships().remove(m));
        playedForRepository.deleteAll(memberships);
        seasonRepository.findAll().forEach(season -> season.getClubs().remove(club));
        playedForRepository.flush();
        clubRepository.delete(club);
    }

    @Transactional
    public Player addPlayer(String firstName, String lastName, LocalDate dateOfBirth, String nationality,
                            List<Position> positions) {
        Player player = new Player(required(firstName, 60), required(lastName, 60),
                validBirthDate(dateOfBirth), required(nationality, 60));
        player.setPositions(validPositions(positions));
        return playerRepository.save(player);
    }

    @Transactional
    public void updatePositions(Long playerId, List<Position> positions) {
        player(playerId).setPositions(validPositions(positions));
    }

    @Transactional
    public void deletePlayer(Long playerId) {
        playerRepository.delete(player(playerId));
    }

    @Transactional
    public void join(Long playerId, Long clubId, LocalDate startDate) {
        Player player = player(playerId);
        Club club = club(clubId);
        if (startDate == null) {
            throw new BettingException("squad.error.date");
        }
        for (PlayedFor membership : player.getMemberships()) {
            if (!startDate.isAfter(membership.getStartDate())) {
                throw new BettingException("squad.error.join.before");
            }
        }
        player.getMemberships().stream()
                .filter(PlayedFor::isCurrent)
                .forEach(current -> current.setEndDate(startDate));
        player.getMemberships().add(new PlayedFor(player, club, startDate));
    }

    @Transactional
    public void leave(Long playerId, Long clubId, LocalDate startDate, LocalDate endDate) {
        PlayedFor membership = player(playerId).getMemberships().stream()
                .filter(m -> m.getClub().getClubId().equals(clubId) && m.getStartDate().equals(startDate))
                .findFirst()
                .orElseThrow(() -> new BettingException("catalog.error.missing"));
        if (endDate == null || !endDate.isAfter(membership.getStartDate())) {
            throw new BettingException("squad.error.end.date");
        }
        membership.setEndDate(endDate);
    }

    @Transactional(readOnly = true)
    public List<Club> clubs() {
        return clubRepository.findAllByOrderByCountryAscNameAsc();
    }

    @Transactional(readOnly = true)
    public List<Player> players() {
        return playerRepository.findAllByOrderByLastNameAscFirstNameAsc();
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> squadSizes() {
        return playerRepository.findAll().stream()
                .map(Player::getCurrentClub)
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(Club::getClubId, Collectors.counting()));
    }

    @Transactional(readOnly = true)
    public Player player(Long playerId) {
        return playerRepository.findById(playerId == null ? -1 : playerId)
                .orElseThrow(() -> new BettingException("catalog.error.missing"));
    }

    private Club club(Long clubId) {
        return clubRepository.findById(clubId == null ? -1 : clubId)
                .orElseThrow(() -> new BettingException("catalog.error.missing"));
    }

    private static LocalDate validBirthDate(LocalDate date) {
        if (date == null || date.isAfter(LocalDate.now().minusYears(MIN_PLAYER_AGE))) {
            throw new BettingException("squad.error.birth", String.valueOf(MIN_PLAYER_AGE));
        }
        return date;
    }

    private static Set<Position> validPositions(List<Position> positions) {
        if (positions == null || positions.isEmpty()) {
            throw new BettingException("squad.error.positions");
        }
        return EnumSet.copyOf(positions);
    }

    private static String required(String value, int max) {
        String clean = value == null ? "" : value.trim();
        if (clean.isEmpty() || clean.length() > max) {
            throw new BettingException("catalog.error.name", String.valueOf(max));
        }
        return clean;
    }

    private static String optional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
