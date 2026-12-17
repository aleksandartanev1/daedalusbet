package daedalus.daedalusbet.web;

import daedalus.daedalusbet.model.Customer;
import daedalus.daedalusbet.service.BetService;
import daedalus.daedalusbet.service.BettingException;
import daedalus.daedalusbet.service.CurrentUserService;
import daedalus.daedalusbet.web.forms.BetForm;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.security.Principal;

@Controller
@RequiredArgsConstructor
public class BetController {

    private final BetService betService;
    private final CurrentUserService currentUserService;

    @GetMapping("/bets/new")
    public String betForm(Model model) {
        model.addAttribute("form", new BetForm());
        return showForm(model);
    }

    @PostMapping("/bets/new")
    public String placeBet(@ModelAttribute("form") BetForm form, BindingResult result,
                           Principal principal, Model model) {
        if (!result.hasErrors()) {
            try {
                betService.placeBet(form, principal.getName());
                return "redirect:/bets?placed";
            } catch (BettingException e) {
                result.reject(e.getMessage());
            }
        }
        return showForm(model);
    }

    @GetMapping("/bets")
    public String bets(Model model) {
        Customer customer = currentUserService.requireCustomer();
        model.addAttribute("customer", customer);
        model.addAttribute("bets", betService.bets(customer));
        model.addAttribute("transactions", betService.transactions(customer));
        return "bets";
    }

    private String showForm(Model model) {
        model.addAttribute("customer", currentUserService.requireCustomer());
        model.addAttribute("events", betService.events());
        return "bet-form";
    }
}
