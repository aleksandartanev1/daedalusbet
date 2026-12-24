package daedalus.daedalusbet.web;

import daedalus.daedalusbet.model.Bet;
import daedalus.daedalusbet.model.BettingMarket;
import daedalus.daedalusbet.model.Event;
import daedalus.daedalusbet.model.MarketType;
import daedalus.daedalusbet.service.BettingException;
import daedalus.daedalusbet.service.CurrentUserService;
import daedalus.daedalusbet.service.EventManagementService;
import daedalus.daedalusbet.service.MarketManagementService;
import daedalus.daedalusbet.web.forms.MarketForm;
import daedalus.daedalusbet.web.forms.OddsForm;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/manage/markets")
@RequiredArgsConstructor
public class MarketManagementController {

    private final MarketManagementService marketService;
    private final EventManagementService eventManagementService;
    private final CurrentUserService currentUserService;

    @GetMapping
    public String markets(Model model) {
        model.addAttribute("events", eventManagementService.eventsWithMarkets());
        return "markets";
    }

    @GetMapping("/events/{eventId}")
    public String eventMarkets(@PathVariable Long eventId, Model model) {
        Event event = eventManagementService.findEvent(eventId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("event", event);
        model.addAttribute("acceptsNewMarkets", eventManagementService.acceptsNewMarkets(event));
        return "event-markets";
    }

    @GetMapping("/new")
    public String newMarket(@RequestParam(required = false) Long eventId,
                            @RequestParam(required = false) MarketType type,
                            Model model) {
        MarketForm form = new MarketForm();
        form.setEventId(eventId);
        form.setType(type);
        return renderNew(form, Map.of(), model);
    }

    @PostMapping("/new")
    public String createMarket(@ModelAttribute("form") MarketForm form, Model model, RedirectAttributes redirect) {
        Map<String, String> errors = eventManagementService.validateMarket(form);
        if (!errors.isEmpty()) {
            return renderNew(form, errors, model);
        }
        try {
            eventManagementService.createMarket(form, currentUserService.requireEmployee());
            redirect.addFlashAttribute("success", "market.created");
            return "redirect:/manage/markets/events/" + form.getEventId();
        } catch (BettingException e) {
            return renderNew(form, Map.of("global", e.getMessage()), model);
        }
    }

    @GetMapping("/{id}/odds")
    public String oddsForm(@PathVariable Long id, Model model) {
        BettingMarket market = marketService.market(id);
        OddsForm form = new OddsForm();
        market.getOptions().forEach(o -> form.getOdds().put(o.getOptionId(), o.getOdds()));
        model.addAttribute("market", market);
        model.addAttribute("form", form);
        return "market-odds";
    }

    @PostMapping("/{id}/odds")
    public String updateOdds(@PathVariable Long id, @ModelAttribute("form") OddsForm form,
                             RedirectAttributes redirect) {
        try {
            marketService.updateOdds(id, form.getOdds(), currentUserService.requireEmployee());
            redirect.addFlashAttribute("success", "market.odds.updated");
            return backToEvent(id);
        } catch (BettingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/manage/markets/{id}/odds";
        }
    }

    @PostMapping("/{id}/suspend")
    public String suspend(@PathVariable Long id, RedirectAttributes redirect) {
        return run(id, redirect, "market.suspended",
                () -> marketService.suspend(id, currentUserService.requireEmployee()));
    }

    @PostMapping("/{id}/reopen")
    public String reopen(@PathVariable Long id, RedirectAttributes redirect) {
        return run(id, redirect, "market.reopened",
                () -> marketService.reopen(id, currentUserService.requireEmployee()));
    }

    @GetMapping("/{id}/void")
    public String voidConfirm(@PathVariable Long id, Model model) {
        List<Bet> bets = marketService.affectedBets(id);
        model.addAttribute("market", marketService.market(id));
        model.addAttribute("betCount", bets.size());
        model.addAttribute("totalStake", bets.stream().map(Bet::getStake).reduce(BigDecimal.ZERO, BigDecimal::add));
        return "market-void";
    }

    @PostMapping("/{id}/void")
    public String voidMarket(@PathVariable Long id, RedirectAttributes redirect) {
        return run(id, redirect, "market.voided",
                () -> marketService.voidMarket(id, currentUserService.requireEmployee()));
    }

    private String backToEvent(Long marketId) {
        return "redirect:/manage/markets/events/" + marketService.market(marketId).getEvent().getEventId();
    }

    private String run(Long marketId, RedirectAttributes redirect, String successKey, Runnable action) {
        try {
            action.run();
            redirect.addFlashAttribute("success", successKey);
        } catch (BettingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return backToEvent(marketId);
    }

    private String renderNew(MarketForm form, Map<String, String> errors, Model model) {
        List<Event> events = eventManagementService.eventsOpenForMarkets();
        Event selected = form.getEventId() == null ? null
                : events.stream().filter(e -> e.getEventId().equals(form.getEventId())).findFirst().orElse(null);
        List<MarketType> types = selected == null ? List.of()
                : MarketType.forEvent(selected).stream()
                .filter(t -> selected.getMarkets().stream().noneMatch(m -> m.getName().equals(t.getMarketName())))
                .toList();
        model.addAttribute("events", events);
        model.addAttribute("types", types);
        model.addAttribute("form", form);
        model.addAttribute("errors", errors);
        model.addAttribute("showOdds", selected != null && form.getType() != null && types.contains(form.getType()));
        return "market-new";
    }
}
