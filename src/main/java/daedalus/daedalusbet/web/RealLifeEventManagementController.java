package daedalus.daedalusbet.web;

import daedalus.daedalusbet.model.RealLifeEvent;
import daedalus.daedalusbet.service.BettingException;
import daedalus.daedalusbet.service.CurrentUserService;
import daedalus.daedalusbet.service.EventManagementService;
import daedalus.daedalusbet.service.EventService;
import daedalus.daedalusbet.service.RealLifeEventService;
import daedalus.daedalusbet.web.forms.RealLifeEventForm;
import daedalus.daedalusbet.web.forms.ResolveEventForm;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.Map;

@Controller
@RequestMapping("/manage/events")
@RequiredArgsConstructor
public class RealLifeEventManagementController {

    private final RealLifeEventService realLifeEventService;
    private final EventManagementService eventManagementService;
    private final EventService eventService;
    private final CurrentUserService currentUserService;

    @GetMapping
    public String events(@RequestParam(defaultValue = "false") boolean overdue, Model model) {
        model.addAttribute("events", realLifeEventService.unresolved(overdue));
        model.addAttribute("overdue", overdue);
        model.addAttribute("now", LocalDateTime.now());
        return "manage-events";
    }

    @GetMapping("/new")
    public String newEvent(Model model) {
        return renderNew(new RealLifeEventForm(), Map.of(), model);
    }

    // BindingResult: невалиден датум останува null и се пријавува како грешка во формата.
    @PostMapping("/new")
    public String createEvent(@ModelAttribute("form") RealLifeEventForm form, BindingResult binding, Model model,
                              RedirectAttributes redirect) {
        Map<String, String> errors = eventManagementService.validateRealLifeEvent(form);
        if (!errors.isEmpty()) {
            return renderNew(form, errors, model);
        }
        try {
            RealLifeEvent event =
                    eventManagementService.createRealLifeEvent(form, currentUserService.requireEmployee());
            redirect.addFlashAttribute("success", "event.created");
            return "redirect:/manage/events/" + event.getEventId();
        } catch (BettingException e) {
            return renderNew(form, Map.of("global", e.getMessage()), model);
        }
    }

    @GetMapping("/{id}")
    public String event(@PathVariable Long id, Model model) {
        return renderEvent(id, new ResolveEventForm(), model);
    }

    @PostMapping("/{id}/resolve")
    public String resolve(@PathVariable Long id, @ModelAttribute("form") ResolveEventForm form,
                          BindingResult binding, Model model, RedirectAttributes redirect) {
        try {
            realLifeEventService.resolve(id, form.getWinners(), form.getOutcomeNote(), form.isSourceConfirmed(),
                    currentUserService.requireEmployee());
            redirect.addFlashAttribute("success", "event.resolved");
            return "redirect:/manage/events/{id}";
        } catch (BettingException e) {
            model.addAttribute("error", e.getMessage());
            return renderEvent(id, form, model);
        }
    }

    @PostMapping("/{id}/cancel")
    public String cancel(@PathVariable Long id, @RequestParam(defaultValue = "") String reason, Model model,
                         RedirectAttributes redirect) {
        try {
            realLifeEventService.cancel(id, reason, currentUserService.requireEmployee());
            redirect.addFlashAttribute("success", "event.cancelled");
            return "redirect:/manage/events/{id}";
        } catch (BettingException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("reason", reason);
            return renderEvent(id, new ResolveEventForm(), model);
        }
    }

    private String renderNew(RealLifeEventForm form, Map<String, String> errors, Model model) {
        model.addAttribute("topics", eventService.realLifeTopics());
        model.addAttribute("form", form);
        model.addAttribute("errors", errors);
        return "manage-event-new";
    }

    private String renderEvent(Long id, ResolveEventForm form, Model model) {
        RealLifeEvent event = realLifeEventService.find(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        LocalDateTime now = LocalDateTime.now();
        model.addAttribute("event", event);
        model.addAttribute("bets", realLifeEventService.bets(event));
        model.addAttribute("form", form);
        model.addAttribute("unresolved", realLifeEventService.isUnresolved(event));
        model.addAttribute("resolvable", realLifeEventService.isResolvable(event, now));
        model.addAttribute("overdue", now.isAfter(event.getResolutionDeadline()));
        return "manage-event";
    }
}
