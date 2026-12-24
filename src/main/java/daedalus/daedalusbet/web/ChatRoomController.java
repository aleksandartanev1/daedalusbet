package daedalus.daedalusbet.web;

import daedalus.daedalusbet.model.ChatRoom;
import daedalus.daedalusbet.model.Employee;
import daedalus.daedalusbet.service.BettingException;
import daedalus.daedalusbet.service.ChatRoomService;
import daedalus.daedalusbet.service.CurrentUserService;
import daedalus.daedalusbet.service.MuteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.function.Consumer;
import java.util.stream.Collectors;

@Controller
@RequestMapping("/manage/chats")
@RequiredArgsConstructor
public class ChatRoomController {

    private final ChatRoomService chatRoomService;
    private final MuteService muteService;
    private final CurrentUserService currentUserService;

    @GetMapping
    public String rooms(Model model) {
        model.addAttribute("rows", chatRoomService.overview());
        return "chat-rooms";
    }

    @PostMapping("/new")
    public String create(@RequestParam Long eventId, RedirectAttributes redirect) {
        try {
            ChatRoom room = chatRoomService.create(eventId, currentUserService.requireEmployee());
            redirect.addFlashAttribute("success", "chat.created");
            return "redirect:/manage/chats/" + room.getChatId();
        } catch (BettingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
            return "redirect:/manage/chats";
        }
    }

    @GetMapping("/{id}")
    public String room(@PathVariable Long id, Model model) {
        ChatRoom room = chatRoomService.find(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        model.addAttribute("room", room);
        model.addAttribute("over", ChatRoomService.isOver(room.getEvent()));
        model.addAttribute("messages", chatRoomService.messages(room));
        model.addAttribute("mutedIds", muteService.active().stream()
                .map(m -> m.getCustomer().getUserId())
                .collect(Collectors.toSet()));
        return "chat-room";
    }

    @PostMapping("/{id}/open")
    public String open(@PathVariable Long id, RedirectAttributes redirect) {
        return change(redirect, "chat.opened", moderator -> chatRoomService.open(id, moderator));
    }

    @PostMapping("/{id}/close")
    public String close(@PathVariable Long id, RedirectAttributes redirect) {
        return change(redirect, "chat.closed", moderator -> chatRoomService.close(id, moderator));
    }

    @PostMapping("/{id}/archive")
    public String archive(@PathVariable Long id, RedirectAttributes redirect) {
        return change(redirect, "chat.archived", moderator -> chatRoomService.archive(id, moderator));
    }

    private String change(RedirectAttributes redirect, String successKey, Consumer<Employee> action) {
        try {
            action.accept(currentUserService.requireEmployee());
            redirect.addFlashAttribute("success", successKey);
        } catch (BettingException e) {
            redirect.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/manage/chats/{id}";
    }
}
