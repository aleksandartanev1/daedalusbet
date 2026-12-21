package daedalus.daedalusbet.web;

import daedalus.daedalusbet.model.Dispute;
import daedalus.daedalusbet.model.RealLifeEvent;
import daedalus.daedalusbet.service.BettingException;
import daedalus.daedalusbet.service.DisputeService;
import daedalus.daedalusbet.web.forms.RaiseDisputeForm;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Controller
@RequiredArgsConstructor
@RequestMapping("/disputes")
public class CustomerDisputeController {

    private final DisputeService disputeService;

    @GetMapping
    public String myDisputes(Model model) {
        model.addAttribute("disputes", disputeService.myDisputes());
        return "my-disputes";
    }

    @GetMapping("/new")
    public String newDispute(@ModelAttribute("form") RaiseDisputeForm form, Model model) {
        return showForm(form, model);
    }

    @PostMapping("/new")
    public String raise(@ModelAttribute("form") RaiseDisputeForm form, Model model) {
        if (form.getEventId() == null) {
            model.addAttribute("error", "dispute.error.event.choose");
            return showForm(form, model);
        }
        try {
            Dispute dispute = disputeService.raise(form.getEventId(), form.getReason());
            return "redirect:/disputes/" + dispute.getDisputeId() + "?raised";
        } catch (BettingException e) {
            model.addAttribute("error", e.getMessage());
            return showForm(form, model);
        }
    }

    @GetMapping("/{id}")
    public String myDispute(@PathVariable Long id, Model model) {
        try {
            model.addAttribute("dispute", disputeService.myDispute(id));
            return "my-dispute";
        } catch (BettingException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND);
        }
    }

    private String showForm(RaiseDisputeForm form, Model model) {
        List<RealLifeEvent> events = disputeService.disputableEvents();
        model.addAttribute("events", events);
        model.addAttribute("event", events.stream()
                .filter(e -> e.getEventId().equals(form.getEventId()))
                .findFirst()
                .orElse(null));
        return "dispute-form";
    }
}
