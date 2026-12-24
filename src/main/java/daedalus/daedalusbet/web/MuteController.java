package daedalus.daedalusbet.web;

import daedalus.daedalusbet.model.Customer;
import daedalus.daedalusbet.model.Mute;
import daedalus.daedalusbet.model.MuteDuration;
import daedalus.daedalusbet.service.BettingException;
import daedalus.daedalusbet.service.CurrentUserService;
import daedalus.daedalusbet.service.MuteService;
import daedalus.daedalusbet.web.forms.MuteForm;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequestMapping("/manage/mutes")
@RequiredArgsConstructor
public class MuteController {

    private final MuteService muteService;
    private final CurrentUserService currentUserService;

    @GetMapping
    public String active(Model model) {
        model.addAttribute("mutes", muteService.active());
        return "mutes";
    }

    @GetMapping("/new")
    public String newMute(@RequestParam(required = false) Long customerId,
                          @RequestParam(required = false) Long roomId, Model model) {
        MuteForm form = new MuteForm();
        form.setCustomerId(customerId);
        form.setRoomId(roomId);
        return renderNew(form, null, model);
    }

    // BindingResult: невалидно времетраење останува null и сервисот го пријавува како грешка.
    @PostMapping("/new")
    public String mute(@ModelAttribute("form") MuteForm form, BindingResult binding, Model model,
                       RedirectAttributes redirect) {
        try {
            muteService.mute(form.getCustomerId(), form.getDuration(), form.getReason(),
                    currentUserService.requireEmployee());
            redirect.addFlashAttribute("success", "mute.created");
            return backTo(form.getRoomId());
        } catch (BettingException e) {
            return renderNew(form, e.getMessage(), model);
        }
    }

    @PostMapping("/{id}/lift")
    public String lift(@PathVariable Long id, @RequestParam(required = false) Long roomId,
                       RedirectAttributes redirect) {
        try {
            boolean stillMuted = muteService.lift(id, currentUserService.requireEmployee());
            redirect.addFlashAttribute("success", stillMuted ? "mute.lifted.still.muted" : "mute.lifted");
        } catch (BettingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return backTo(roomId);
    }

    private static String backTo(Long roomId) {
        return roomId == null ? "redirect:/manage/mutes" : "redirect:/manage/chats/" + roomId;
    }

    private String renderNew(MuteForm form, String error, Model model) {
        List<Customer> customers = muteService.customers();
        Customer selected = customers.stream()
                .filter(c -> form.getCustomerId() != null && c.getUserId() == form.getCustomerId())
                .findFirst().orElse(null);
        List<Mute> history = selected == null ? List.of() : muteService.history(selected);
        LocalDateTime now = LocalDateTime.now();
        model.addAttribute("customers", customers);
        model.addAttribute("selected", selected);
        model.addAttribute("history", history);
        model.addAttribute("activeMutes", history.stream().filter(m -> m.isActive(now)).toList());
        model.addAttribute("durations", MuteDuration.values());
        model.addAttribute("form", form);
        model.addAttribute("error", error);
        return "mute-new";
    }
}
