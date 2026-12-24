package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.*;
import daedalus.daedalusbet.web.forms.MarketForm;
import daedalus.daedalusbet.web.forms.MatchForm;
import daedalus.daedalusbet.web.forms.RealLifeEventForm;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class EventManagementService {

    private static final BigDecimal MIN_ODDS = new BigDecimal("1.01");
    private static final int MAX_ROUND_LENGTH = 50;
    private static final int MAX_NAME_LENGTH = 150;
    private static final int MAX_DESCRIPTION_LENGTH = 1000;
    private static final int MAX_RULES_LENGTH = 2000;
    private static final int MAX_SOURCE_LENGTH = 255;

    private final SeasonRepository seasonRepository;
    private final ClubRepository clubRepository;
    private final TopicRepository topicRepository;
    private final EventRepository eventRepository;
    private final BettingMarketRepository marketRepository;
    private final MatchRepository matchRepository;

    @Transactional(readOnly = true)
    public Map<String, String> validateMatch(MatchForm form) {
        Map<String, String> errors = new LinkedHashMap<>();
        Season season = form.getSeasonId() == null ? null : seasonRepository.findById(form.getSeasonId()).orElse(null);
        if (season == null) {
            errors.put("seasonId", "manage.error.season");
            return errors;
        }
        Set<Long> seasonClubs = new HashSet<>();
        season.getClubs().forEach(c -> seasonClubs.add(c.getClubId()));

        if (form.getHomeClubId() == null || !seasonClubs.contains(form.getHomeClubId())) {
            errors.put("homeClubId", "manage.error.club.season");
        }
        if (form.getAwayClubId() == null || !seasonClubs.contains(form.getAwayClubId())) {
            errors.put("awayClubId", "manage.error.club.season");
        } else if (form.getAwayClubId().equals(form.getHomeClubId())) {
            errors.put("awayClubId", "manage.error.club.same");
        }
        if (form.getStartTime() == null || !form.getStartTime().isAfter(LocalDateTime.now())) {
            errors.put("startTime", "manage.error.start.future");
        }
        if (isBlank(form.getRound()) || form.getRound().trim().length() > MAX_ROUND_LENGTH) {
            errors.put("round", "manage.error.round");
        }
        return errors;
    }

    @Transactional
    public Match createMatch(MatchForm form, Employee reporter) {
        requireEventReporter(reporter);
        Season season = seasonRepository.findById(form.getSeasonId()).orElseThrow();
        Club home = clubRepository.findById(form.getHomeClubId()).orElseThrow();
        Club away = clubRepository.findById(form.getAwayClubId()).orElseThrow();

        Match match = new Match();
        match.setName(home.getName() + " – " + away.getName());
        match.setDescription(blankToNull(form.getRound()));
        match.setRound(blankToNull(form.getRound()));
        match.setStartTimeDate(form.getStartTime());
        match.setStatus(EventStatus.SCHEDULED);
        match.setEnteredBy(reporter);
        match.setSeason(season);
        match.setHomeClub(home);
        match.setAwayClub(away);
        match.setChatRoom(new ChatRoom(match, LocalDateTime.now()));
        return eventRepository.save(match);
    }

    @Transactional(readOnly = true)
    public List<Match> postponedMatches() {
        return matchRepository.findByStatusInOrderByStartTimeDate(List.of(EventStatus.POSTPONED));
    }

    @Transactional
    public void rescheduleMatch(Long matchId, LocalDateTime newStart, Employee reporter) {
        requireEventReporter(reporter);
        Match match = eventRepository.lockById(matchId)
                .filter(Match.class::isInstance)
                .map(Match.class::cast)
                .orElseThrow(() -> new BettingException("error.event.missing"));
        if (match.getStatus() != EventStatus.POSTPONED) {
            throw new BettingException("manage.error.not.postponed");
        }
        if (newStart == null || !newStart.isAfter(LocalDateTime.now())) {
            throw new BettingException("manage.error.start.future");
        }
        Season season = match.getSeason();
        if (newStart.toLocalDate().isBefore(season.getStartDate())
                || newStart.toLocalDate().isAfter(season.getEndDate())) {
            throw new BettingException("manage.error.start.season");
        }
        match.setStartTimeDate(newStart);
        match.setStatus(EventStatus.SCHEDULED);
        // Отворен пазар би примал облози веднаш; повторно го отвора менаџерот за коефициенти по проверка.
        marketRepository.changeStatusByEvent(match, MarketStatus.OPEN, MarketStatus.SUSPENDED);
    }

    @Transactional(readOnly = true)
    public Map<String, String> validateRealLifeEvent(RealLifeEventForm form) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (isBlank(form.getName())) {
            errors.put("name", "manage.error.required");
        } else if (tooLong(form.getName(), MAX_NAME_LENGTH)) {
            errors.put("name", "manage.error.too.long");
        }
        if (tooLong(form.getDescription(), MAX_DESCRIPTION_LENGTH)) {
            errors.put("description", "manage.error.too.long");
        }
        if (form.getTopicIds() == null || topicRepository.findAllRealLifeTopics().stream()
                .noneMatch(t -> form.getTopicIds().contains(t.getTopicId()))) {
            errors.put("topicIds", "manage.error.topic");
        }
        if (isBlank(form.getRules())) {
            errors.put("rules", "manage.error.required");
        } else if (tooLong(form.getRules(), MAX_RULES_LENGTH)) {
            errors.put("rules", "manage.error.too.long");
        }
        if (isBlank(form.getResolutionSource())) {
            errors.put("resolutionSource", "manage.error.required");
        } else if (tooLong(form.getResolutionSource(), MAX_SOURCE_LENGTH)) {
            errors.put("resolutionSource", "manage.error.too.long");
        }
        if (form.getStartTime() == null) {
            errors.put("startTime", "manage.error.required");
        }
        if (form.getClosesAt() == null) {
            errors.put("closesAt", "manage.error.required");
        } else if (form.getStartTime() != null && !form.getClosesAt().isAfter(form.getStartTime())) {
            errors.put("closesAt", "manage.error.closes.after.start");
        } else if (!form.getClosesAt().isAfter(LocalDateTime.now())) {
            errors.put("closesAt", "manage.error.start.future");
        }
        if (form.getResolutionDeadline() == null) {
            errors.put("resolutionDeadline", "manage.error.required");
        } else if (form.getClosesAt() != null && form.getResolutionDeadline().isBefore(form.getClosesAt())) {
            errors.put("resolutionDeadline", "manage.error.deadline.after.closes");
        }
        return errors;
    }

    @Transactional
    public RealLifeEvent createRealLifeEvent(RealLifeEventForm form, Employee reporter) {
        requireEventReporter(reporter);
        RealLifeEvent event = new RealLifeEvent();
        event.setName(form.getName().trim());
        event.setDescription(blankToNull(form.getDescription()));
        event.setStartTimeDate(form.getStartTime());
        event.setStatus(EventStatus.SCHEDULED);
        event.setEnteredBy(reporter);
        event.setRules(form.getRules().trim());
        event.setResolutionSource(form.getResolutionSource().trim());
        event.setClosesAt(form.getClosesAt());
        event.setResolutionDeadline(form.getResolutionDeadline());
        topicRepository.findAllRealLifeTopics().stream()
                .filter(t -> form.getTopicIds().contains(t.getTopicId()))
                .forEach(t -> event.getTopics().add(t));
        event.setChatRoom(new ChatRoom(event, LocalDateTime.now()));
        return eventRepository.save(event);
    }

    @Transactional(readOnly = true)
    public Map<String, String> validateMarket(MarketForm form) {
        Map<String, String> errors = new LinkedHashMap<>();
        Event event = form.getEventId() == null ? null : eventRepository.findById(form.getEventId()).orElse(null);
        if (event == null || !event.acceptsBets(LocalDateTime.now()) && !opensLater(event)) {
            errors.put("eventId", "manage.error.event.started");
            return errors;
        }
        if (form.getType() == null || !MarketType.forEvent(event).contains(form.getType())) {
            errors.put("type", "manage.error.market.type");
            return errors;
        }
        boolean exists = event.getMarkets().stream()
                .anyMatch(m -> m.getName().equals(form.getType().getMarketName()));
        if (exists) {
            errors.put("type", "manage.error.market.exists");
        }
        int needed = form.getType().getOptions().size();
        if (form.getOdds() == null || form.getOdds().size() < needed
                || form.getOdds().subList(0, needed).stream().anyMatch(o -> o == null || o.compareTo(MIN_ODDS) < 0)) {
            errors.put("odds", "error.odds.min");
        }
        return errors;
    }

    @Transactional
    public BettingMarket createMarket(MarketForm form, Employee manager) {
        Event event = eventRepository.findById(form.getEventId()).orElseThrow();
        BettingMarket market = new BettingMarket(form.getType().getMarketName(), event, manager);
        market.setDescription(blankToNull(form.getDescription()));
        List<String> options = form.getType().getOptions();
        for (int i = 0; i < options.size(); i++) {
            market.getOptions().add(new BetOption(options.get(i), form.getOdds().get(i), market));
        }
        event.getMarkets().add(market);
        return marketRepository.save(market);
    }

    /** Настани чии пазари може да се управуваат: сите што не се завршени или откажани. */
    @Transactional(readOnly = true)
    public List<Event> eventsWithMarkets() {
        return eventRepository.findAll().stream()
                .filter(e -> e.getStatus() != EventStatus.FINISHED && e.getStatus() != EventStatus.CANCELLED)
                .sorted(Comparator.comparing(Event::getStartTimeDate))
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<Event> findEvent(Long eventId) {
        return eventRepository.findById(eventId);
    }

    public boolean acceptsNewMarkets(Event event) {
        return event.acceptsBets(LocalDateTime.now()) || opensLater(event);
    }

    @Transactional(readOnly = true)
    public List<Event> eventsOpenForMarkets() {
        LocalDateTime now = LocalDateTime.now();
        return eventRepository.findAll().stream()
                .filter(e -> e.acceptsBets(now) || opensLater(e))
                .sorted(Comparator.comparing(Event::getStartTimeDate))
                .toList();
    }

    private static boolean opensLater(Event event) {
        return event instanceof RealLifeEvent r
                && event.getStatus() == EventStatus.SCHEDULED
                && LocalDateTime.now().isBefore(r.getStartTimeDate());
    }

    private static void requireEventReporter(Employee employee) {
        if (employee == null || employee.getRole() != EmployeeRole.EVENT_REPORTER) {
            throw new BettingException("error.event.reporter.only");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static boolean tooLong(String value, int max) {
        return value != null && value.trim().length() > max;
    }

    private static String blankToNull(String value) {
        return isBlank(value) ? null : value.trim();
    }
}
