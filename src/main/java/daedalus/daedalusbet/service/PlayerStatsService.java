package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.EventRepository;
import daedalus.daedalusbet.repository.PerformsRepository;
import daedalus.daedalusbet.repository.PlayedForRepository;
import daedalus.daedalusbet.web.forms.PlayerStatsForm;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
@RequiredArgsConstructor
public class PlayerStatsService {

    private final EventRepository eventRepository;
    private final PlayedForRepository playedForRepository;
    private final PerformsRepository performsRepository;
    private final EntityManager entityManager;

    /** stats е null додека за играчот нема внесена статистика. */
    public record PlayerRow(Player player, Club club, Performs stats) { }

    /** Играчи со договор на денот на натпреварот, заедно со секој што веќе има статистика. */
    @Transactional(readOnly = true)
    public List<PlayerRow> players(Match match) {
        Map<Long, PlayerRow> rows = new LinkedHashMap<>();
        for (Performs p : performsRepository.findByMatch(match)) {
            rows.put(p.getPlayer().getPlayerId(), new PlayerRow(p.getPlayer(), p.getClub(), p));
        }
        for (PlayedFor p : playedForRepository.findSquads(
                List.of(match.getHomeClub(), match.getAwayClub()), match.getStartTimeDate().toLocalDate())) {
            rows.putIfAbsent(p.getPlayer().getPlayerId(), new PlayerRow(p.getPlayer(), p.getClub(), null));
        }
        return List.copyOf(rows.values());
    }

    @Transactional(readOnly = true)
    public Optional<PlayerRow> player(Match match, Long playerId) {
        return players(match).stream().filter(r -> r.player().getPlayerId().equals(playerId)).findFirst();
    }

    /** Нова статистика се внесува само во живо; веќе внесената може да се коригира и по завршувањето. */
    public boolean isEditable(Match match, PlayerRow row) {
        return match.isLive() || match.isFinished() && row.stats() != null;
    }

    @Transactional
    public void save(Long matchId, Long playerId, PlayerStatsForm form, Employee reporter) {
        if (reporter == null || reporter.getRole() != EmployeeRole.EVENT_REPORTER) {
            throw new BettingException("error.event.reporter.only");
        }
        Match match = eventRepository.lockById(matchId)
                .filter(Match.class::isInstance)
                .map(Match.class::cast)
                .orElseThrow(() -> new BettingException("error.not.match"));
        PlayerRow row = player(match, playerId).orElseThrow(() -> new BettingException("stats.error.player"));
        if (!isEditable(match, row)) {
            throw new BettingException("stats.error.not.editable");
        }
        check(match, row, form);

        Performs stats = row.stats() == null ? new Performs(match, row.player(), row.club()) : row.stats();
        stats.setStarted(form.isStarted());
        stats.setMinutes(form.getMinutes());
        stats.setGoals(form.getGoals());
        stats.setAssists(form.getAssists());
        stats.setYellowCards(form.getYellowCards());
        stats.setRedCard(form.isRedCard());
        if (row.stats() == null) {
            entityManager.persist(stats);
        }
    }

    private void check(Match match, PlayerRow row, PlayerStatsForm form) {
        if (!between(form.getMinutes(), Performs.MAX_MINUTES)) {
            throw new BettingException("stats.error.minutes");
        }
        if (!between(form.getYellowCards(), Performs.MAX_YELLOW)) {
            throw new BettingException("stats.error.yellow");
        }
        Integer clubScore = row.club().getClubId().equals(match.getHomeClub().getClubId())
                ? match.getHomeScore() : match.getAwayScore();
        int score = clubScore == null ? 0 : clubScore;
        if (!between(form.getGoals(), score)
                || form.getGoals() + performsRepository.goalsOfOthers(match, row.club(), row.player()) > score) {
            throw new BettingException("stats.error.goals");
        }
        if (!between(form.getAssists(), score)) {
            throw new BettingException("stats.error.assists");
        }
    }

    private static boolean between(Integer value, int max) {
        return value != null && value >= 0 && value <= max;
    }
}
