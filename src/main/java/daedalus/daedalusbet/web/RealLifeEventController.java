package daedalus.daedalusbet.web;

import daedalus.daedalusbet.model.RealLifeEvent;
import daedalus.daedalusbet.service.EventService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

@Controller
@RequestMapping("/events")
@RequiredArgsConstructor
public class RealLifeEventController {

    private final EventService eventService;

    @GetMapping
    public String search(@RequestParam(required = false) Long topicId, Model model) {
        model.addAttribute("topics", eventService.realLifeTopics());
        model.addAttribute("events", eventService.realLifeEvents(topicId));
        model.addAttribute("topicId", topicId);
        return "events";
    }

    @GetMapping("/archive")
    public String archive(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                          Model model) {
        LocalDate end = to == null ? LocalDate.now() : to;
        LocalDate start = from == null ? end.withDayOfMonth(1) : from;
        model.addAttribute("from", start);
        model.addAttribute("to", end);
        model.addAttribute("invalidPeriod", end.isBefore(start));
        model.addAttribute("events", eventService.resolvedEvents(start, end));
        return "events-archive";
    }

    @GetMapping("/{id}")
    public String event(@PathVariable Long id, Model model) {
        RealLifeEvent event = eventService.findRealLifeEvent(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("event", event);
        return "event";
    }
}
