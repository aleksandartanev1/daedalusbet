package daedalus.daedalusbet.web;

import daedalus.daedalusbet.model.Dispute;
import daedalus.daedalusbet.service.BettingException;
import daedalus.daedalusbet.service.DisputeService;
import daedalus.daedalusbet.web.forms.DisputeForm;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/disputes")
@RequiredArgsConstructor
public class DisputeController {

    private final DisputeService disputeService;

    @GetMapping
    public String disputes(Model model) {
        model.addAttribute("disputes", disputeService.openDisputes());
        return "disputes";
    }

    @GetMapping("/{id}")
    public String dispute(@PathVariable Long id, Model model) {
        Dispute dispute = disputeService.dispute(id);
        model.addAttribute("dispute", dispute);
        model.addAttribute("bets", disputeService.relatedBets(dispute));
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new DisputeForm());
        }
        return "dispute";
    }

    @PostMapping("/{id}/reject")
    public String reject(@PathVariable Long id, RedirectAttributes redirect) {
        try {
            disputeService.reject(id);
            redirect.addFlashAttribute("success", "dispute.rejected");
        } catch (BettingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/admin/disputes/{id}";
    }

    @PostMapping("/{id}/accept")
    public String accept(@PathVariable Long id, @ModelAttribute("form") DisputeForm form, RedirectAttributes redirect) {
        try {
            disputeService.accept(id, form.getWinners(), form.getOutcomeNote());
            redirect.addFlashAttribute("success", "dispute.accepted");
        } catch (BettingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            redirect.addFlashAttribute("form", form);
        }
        return "redirect:/admin/disputes/{id}";
    }
}
