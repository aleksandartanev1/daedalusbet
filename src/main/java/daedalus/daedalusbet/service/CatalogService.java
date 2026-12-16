package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CatalogService {

    public static final List<String> COMPETITION_TYPES = List.of("league", "cup", "tournament");

    private final TopicRepository topicRepository;
    private final CompetitionRepository competitionRepository;
    private final SeasonRepository seasonRepository;
    private final ClubRepository clubRepository;
    private final MatchRepository matchRepository;

    @Transactional
    public Sport addSport(String name) {
        String clean = required(name, 60);
        if (topicRepository.existsByNameIgnoreCase(clean)) {
            throw new BettingException("catalog.error.topic.exists", clean);
        }
        return topicRepository.save(new Sport(clean));
    }

    @Transactional
    public void deleteSport(Long sportId) {
        Sport sport = sport(sportId);
        if (competitionRepository.existsBySport(sport)) {
            throw new BettingException("catalog.error.sport.used");
        }
        topicRepository.delete(sport);
    }

    @Transactional
    public Competition addCompetition(String name, String type, String country, Long sportId) {
        String clean = required(name, 100);
        if (!COMPETITION_TYPES.contains(type)) {
            throw new BettingException("catalog.error.type");
        }
        String cleanCountry = country == null || country.isBlank() ? null : country.trim();
        return competitionRepository.save(new Competition(clean, type, cleanCountry, sport(sportId)));
    }

    @Transactional
    public void deleteCompetition(Long competitionId) {
        Competition competition = competition(competitionId);
        if (seasonRepository.existsByCompetition(competition)) {
            throw new BettingException("catalog.error.competition.used");
        }
        competitionRepository.delete(competition);
    }

    @Transactional
    public Season addSeason(Long competitionId, String name, LocalDate start, LocalDate end) {
        Competition competition = competition(competitionId);
        String clean = required(name, 50);
        if (start == null || end == null || !end.isAfter(start)) {
            throw new BettingException("catalog.error.season.dates");
        }
        if (seasonRepository.existsByCompetitionAndNameIgnoreCase(competition, clean)) {
            throw new BettingException("catalog.error.season.exists", clean);
        }
        return seasonRepository.save(new Season(clean, start, end, competition));
    }

    @Transactional
    public void deleteSeason(Long seasonId) {
        Season season = season(seasonId);
        if (matchRepository.existsBySeason(season)) {
            throw new BettingException("catalog.error.season.used");
        }
        seasonRepository.delete(season);
    }

    @Transactional
    public void setSeasonClubs(Long seasonId, List<Long> clubIds) {
        Season season = season(seasonId);
        Set<Club> chosen = new HashSet<>(clubRepository.findAllById(clubIds == null ? List.of() : clubIds));
        for (Club club : season.getClubs()) {
            if (!chosen.contains(club) && matchRepository.clubPlaysInSeason(season, club)) {
                throw new BettingException("catalog.error.club.has.matches", club.getName());
            }
        }
        season.getClubs().clear();
        season.getClubs().addAll(chosen);
    }

    @Transactional(readOnly = true)
    public List<Sport> sports() {
        return topicRepository.findAllSports();
    }

    @Transactional(readOnly = true)
    public List<Competition> competitions() {
        return competitionRepository.findAllByOrderBySportTopicIdAscNameAsc();
    }

    @Transactional(readOnly = true)
    public List<Season> seasons() {
        return seasonRepository.findAllByOrderByCompetitionCompetitionIdAscStartDateDesc();
    }

    @Transactional(readOnly = true)
    public List<Club> clubs() {
        return clubRepository.findAllByOrderByCountryAscNameAsc();
    }

    @Transactional(readOnly = true)
    public Season season(Long seasonId) {
        return seasonRepository.findById(seasonId).orElseThrow(() -> new BettingException("catalog.error.missing"));
    }

    private Sport sport(Long sportId) {
        return topicRepository.findById(sportId == null ? -1 : sportId)
                .filter(Sport.class::isInstance).map(Sport.class::cast)
                .orElseThrow(() -> new BettingException("catalog.error.missing"));
    }

    private Competition competition(Long competitionId) {
        return competitionRepository.findById(competitionId == null ? -1 : competitionId)
                .orElseThrow(() -> new BettingException("catalog.error.missing"));
    }

    private static String required(String value, int max) {
        String clean = value == null ? "" : value.trim();
        if (clean.isEmpty() || clean.length() > max) {
            throw new BettingException("catalog.error.name", String.valueOf(max));
        }
        return clean;
    }
}
