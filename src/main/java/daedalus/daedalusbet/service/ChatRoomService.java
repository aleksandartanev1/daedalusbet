package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.ChatRoomRepository;
import daedalus.daedalusbet.repository.EventRepository;
import daedalus.daedalusbet.repository.MessageRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Статуси: open (се пишува), closed (само за читање), archived (историја, крајна состојба). */
@Service
@RequiredArgsConstructor
public class ChatRoomService {

    private static final String OPEN = "open";
    private static final String CLOSED = "closed";
    private static final String ARCHIVED = "archived";

    private final ChatRoomRepository chatRoomRepository;
    private final EventRepository eventRepository;
    private final MessageRepository messageRepository;

    /** room е null за настан што нема соба. */
    public record RoomRow(Event event, ChatRoom room, boolean match, boolean over) { }

    /** Отворена соба има смисла само пред и за време на настанот; по крајот се затвора автоматски. */
    public static boolean isOver(Event event) {
        return event.getStatus() == EventStatus.FINISHED || event.getStatus() == EventStatus.CANCELLED;
    }

    @Transactional(readOnly = true)
    public List<RoomRow> overview() {
        return eventRepository.findAll().stream()
                .sorted(Comparator.comparing(Event::getEventId))
                .map(e -> new RoomRow(e, e.getChatRoom(), e instanceof Match, isOver(e)))
                .toList();
    }

    @Transactional(readOnly = true)
    public Optional<ChatRoom> find(Long chatId) {
        return chatRoomRepository.findById(chatId);
    }

    @Transactional(readOnly = true)
    public List<Message> messages(ChatRoom room) {
        return messageRepository.findByChatRoomAndMessageIdGreaterThanOrderByMessageId(room, 0L);
    }

    @Transactional
    public ChatRoom create(Long eventId, Employee moderator) {
        requireModerator(moderator);
        Event event = eventRepository.lockById(eventId)
                .orElseThrow(() -> new BettingException("error.event.missing"));
        if (event.getChatRoom() != null) {
            throw new BettingException("chat.error.exists");
        }
        if (isOver(event)) {
            throw new BettingException("chat.error.event.over");
        }
        ChatRoom room = new ChatRoom(event, LocalDateTime.now());
        event.setChatRoom(room);
        return chatRoomRepository.save(room);
    }

    @Transactional
    public void open(Long chatId, Employee moderator) {
        changeStatus(chatId, CLOSED, OPEN, "chat.error.not.closed", moderator);
    }

    @Transactional
    public void close(Long chatId, Employee moderator) {
        changeStatus(chatId, OPEN, CLOSED, "chat.error.not.open", moderator);
    }

    @Transactional
    public void archive(Long chatId, Employee moderator) {
        changeStatus(chatId, CLOSED, ARCHIVED, "chat.error.not.closed", moderator);
    }

    private void changeStatus(Long chatId, String from, String to, String error, Employee moderator) {
        requireModerator(moderator);
        ChatRoom room = chatRoomRepository.lockById(chatId)
                .orElseThrow(() -> new BettingException("chat.error.missing"));
        if (!from.equals(room.getStatus())) {
            throw new BettingException(error);
        }
        if (OPEN.equals(to) && isOver(room.getEvent())) {
            throw new BettingException("chat.error.event.over");
        }
        room.setStatus(to);
    }

    private static void requireModerator(Employee employee) {
        if (employee == null || employee.getRole() != EmployeeRole.MODERATOR) {
            throw new BettingException("mute.error.moderator.only");
        }
    }
}
