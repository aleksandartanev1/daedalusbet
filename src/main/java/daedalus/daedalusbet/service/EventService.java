package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class EventService {

    private final EventRepository eventRepository;
    private final MatchRepository matchRepository;
    private final RealLifeEventRepository realLifeEventRepository;
    private final BettingMarketRepository marketRepository;
    private final BetOptionRepository optionRepository;
    private final CompetitionRepository competitionRepository;
    private final TopicRepository topicRepository;
    private final PerformsRepository performsRepository;

    public List<Match> liveMatches() {
        return matchRepository.findByStatusInOrderByStartTimeDate(List.of(EventStatus.LIVE));
    }

    public List<Match> matchesOn(LocalDate day, Long sportId) {
        return matchRepository.findByStartTimeDateGreaterThanEqualAndStartTimeDateLessThanOrderByStartTimeDate(
                        day.atStartOfDay(), day.plusDays(1).atStartOfDay()).stream()
                .filter(m -> sportId == null || m.getCompetition().getSport().getTopicId().equals(sportId))
                .toList();
    }

    public List<RealLifeEvent> predictionsResolvedOn(LocalDate day) {
        return realLifeEventRepository.findByResolvedAtGreaterThanEqualAndResolvedAtLessThanOrderByResolvedAt(
                day.atStartOfDay(), day.plusDays(1).atStartOfDay());
    }

    public List<RealLifeEvent> predictionsClosingOn(LocalDate day) {
        return realLifeEventRepository.findByResolvedByIsNullAndClosesAtGreaterThanEqualAndClosesAtLessThanOrderByClosesAt(
                day.atStartOfDay(), day.plusDays(1).atStartOfDay());
    }

    public List<Match> finishedMatches(Long sportId) {
        return matchRepository.findByStatusOrderByStartTimeDateDesc(EventStatus.FINISHED).stream()
                .filter(m -> sportId == null || m.getCompetition().getSport().getTopicId().equals(sportId))
                .toList();
    }

    public List<Match> upcomingMatches() {
        return matchRepository.findByStatusInOrderByStartTimeDate(List.of(EventStatus.SCHEDULED));
    }

    public List<Match> upcomingMatches(LocalDate from, LocalDate to) {
        return matchRepository.findByStatusAndStartTimeDateGreaterThanEqualAndStartTimeDateLessThanOrderByStartTimeDate(
                EventStatus.SCHEDULED, from.atStartOfDay(), to.plusDays(1).atStartOfDay());
    }

    public List<Match> openMatches() {
        return matchRepository.findByStatusInOrderByStartTimeDate(List.of(EventStatus.LIVE, EventStatus.SCHEDULED));
    }

    public List<Match> searchMatches(Long sportId, Long competitionId, EventStatus status, LocalDate day,
                                     List<String> terms) {
        List<EventStatus> statuses = status == null
                ? List.of(EventStatus.SCHEDULED, EventStatus.LIVE)
                : List.of(status);
        List<String> needles = terms.stream()
                .filter(t -> t != null && !t.isBlank())
                .map(t -> t.trim().toLowerCase(Locale.ROOT))
                .toList();
        return matchRepository.search(sportId, competitionId, statuses).stream()
                .filter(m -> day == null || m.getStartTimeDate().toLocalDate().equals(day))
                .filter(m -> needles.isEmpty() || needles.stream().anyMatch(n ->
                        m.getHomeClub().getName().toLowerCase(Locale.ROOT).contains(n)
                                || m.getAwayClub().getName().toLowerCase(Locale.ROOT).contains(n)))
                .toList();
    }

    public List<RealLifeEvent> realLifeEvents(Long topicId) {
        return realLifeEventRepository.findByTopic(topicId);
    }

    public Optional<RealLifeEvent> findRealLifeEvent(Long id) {
        return realLifeEventRepository.findById(id);
    }

    public List<RealLifeEvent> resolvedEvents(LocalDate from, LocalDate to) {
        return realLifeEventRepository
                .findByStatusAndResolvedAtGreaterThanEqualAndResolvedAtLessThanOrderByResolvedAtDesc(
                        EventStatus.FINISHED, from.atStartOfDay(), to.plusDays(1).atStartOfDay());
    }

    public List<RealLifeEvent> unresolvedRealLifeEvents() {
        return realLifeEventRepository.findByResolvedByIsNullOrderByClosesAt();
    }

    public Event getEvent(Long id) {
        return eventRepository.findById(id).orElseThrow(() -> new BettingException("error.event.missing"));
    }

    public Optional<Match> findMatch(Long id) {
        return matchRepository.findById(id);
    }

    public List<Performs> performances(Match match) {
        return performsRepository.findByMatch(match);
    }

    public List<BetOption> openOptions(Long eventId) {
        return optionRepository.findByMarketEventEventIdAndMarketStatusAndResultOrderByMarketMarketIdAscOptionIdAsc(
                eventId, MarketStatus.OPEN, OptionResult.PENDING);
    }

    public BetOption getOption(Long id) {
        return optionRepository.findById(id).orElseThrow(() -> new BettingException("error.option.missing"));
    }

    public List<BetOption> getOptions(List<Long> ids) {
        return ids.stream().map(this::getOption).toList();
    }

    public List<BettingMarket> activeMarkets() {
        return marketRepository.findAll().stream()
                .filter(m -> m.getStatus() != MarketStatus.SETTLED)
                .toList();
    }

    public List<Competition> competitions(Long sportId) {
        return competitionRepository.findAllByOrderBySportTopicIdAscNameAsc().stream()
                .filter(c -> sportId == null || c.getSport().getTopicId().equals(sportId))
                .toList();
    }

    public List<Sport> sports() {
        return topicRepository.findAllSports();
    }

    public List<RealLifeTopic> realLifeTopics() {
        return topicRepository.findAllRealLifeTopics();
    }
}
