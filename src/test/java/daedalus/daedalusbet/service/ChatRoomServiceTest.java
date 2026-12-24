package daedalus.daedalusbet.service;

import daedalus.daedalusbet.model.*;
import daedalus.daedalusbet.repository.ChatRoomRepository;
import daedalus.daedalusbet.repository.EventRepository;
import daedalus.daedalusbet.repository.MessageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ChatRoomServiceTest {

    private final ChatRoomRepository chatRoomRepository = mock(ChatRoomRepository.class);
    private final EventRepository eventRepository = mock(EventRepository.class);
    private final ChatRoomService service = new ChatRoomService(
            chatRoomRepository, eventRepository, mock(MessageRepository.class));

    private final Employee moderator = employee(EmployeeRole.MODERATOR);
    private final Match match = new Match();
    private final RealLifeEvent event = new RealLifeEvent();
    private final ChatRoom room = new ChatRoom(event, LocalDateTime.now());

    @BeforeEach
    void seed() {
        match.setEventId(4L);
        event.setEventId(5L);
        event.setChatRoom(room);
        when(eventRepository.lockById(4L)).thenReturn(Optional.of(match));
        when(eventRepository.lockById(5L)).thenReturn(Optional.of(event));
        when(chatRoomRepository.lockById(1L)).thenReturn(Optional.of(room));
        when(chatRoomRepository.save(any(ChatRoom.class))).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void listsEventsWithAndWithoutRoom() {
        when(eventRepository.findAll()).thenReturn(List.of(event, match));

        List<ChatRoomService.RoomRow> rows = service.overview();

        assertSame(match, rows.get(0).event());
        assertTrue(rows.get(0).match());
        assertTrue(rows.get(0).room() == null);
        assertSame(room, rows.get(1).room());
        assertFalse(rows.get(1).match());
    }

    @Test
    void createsOpenRoomOnlyOncePerEvent() {
        ChatRoom created = service.create(4L, moderator);

        assertTrue(created.isOpen());
        assertSame(match, created.getEvent());
        assertRejected("chat.error.exists", () -> service.create(4L, moderator));
        assertRejected("chat.error.exists", () -> service.create(5L, moderator));
        assertRejected("error.event.missing", () -> service.create(99L, moderator));
    }

    @Test
    void closesReopensAndArchives() {
        assertRejected("chat.error.not.closed", () -> service.open(1L, moderator));
        assertRejected("chat.error.not.closed", () -> service.archive(1L, moderator));
        service.close(1L, moderator);
        assertEquals("closed", room.getStatus());
        assertRejected("chat.error.not.open", () -> service.close(1L, moderator));
        service.open(1L, moderator);
        assertEquals("open", room.getStatus());
        service.close(1L, moderator);
        service.archive(1L, moderator);
        assertEquals("archived", room.getStatus());
        assertRejected("chat.error.not.closed", () -> service.open(1L, moderator));
        assertRejected("chat.error.not.closed", () -> service.archive(1L, moderator));
        assertRejected("chat.error.missing", () -> service.close(99L, moderator));
    }

    @Test
    void finishedEventCannotGetOpenRoom() {
        for (EventStatus status : List.of(EventStatus.FINISHED, EventStatus.CANCELLED)) {
            match.setStatus(status);
            assertRejected("chat.error.event.over", () -> service.create(4L, moderator));
        }
        room.setStatus("closed");
        event.setStatus(EventStatus.FINISHED);
        assertRejected("chat.error.event.over", () -> service.open(1L, moderator));
        service.archive(1L, moderator);
        assertEquals("archived", room.getStatus());

        for (EventStatus status : List.of(EventStatus.SCHEDULED, EventStatus.LIVE, EventStatus.POSTPONED)) {
            match.setChatRoom(null);
            match.setStatus(status);
            assertTrue(service.create(4L, moderator).isOpen());
        }
    }

    @Test
    void onlyModeratorManagesRooms() {
        Employee reporter = employee(EmployeeRole.EVENT_REPORTER);
        assertRejected("mute.error.moderator.only", () -> service.create(4L, reporter));
        assertRejected("mute.error.moderator.only", () -> service.close(1L, reporter));
        assertEquals("open", room.getStatus());
    }

    private static void assertRejected(String key, Runnable action) {
        BettingException e = assertThrows(BettingException.class, action::run);
        assertEquals(key, e.getMessage());
    }

    private static Employee employee(EmployeeRole role) {
        return new Employee(2, "user", "user@example.com", "x", LocalDate.of(1990, 1, 1), role);
    }
}
