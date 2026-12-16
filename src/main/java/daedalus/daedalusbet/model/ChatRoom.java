package daedalus.daedalusbet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "chat_rooms")
@Getter
@Setter
@NoArgsConstructor
public class ChatRoom {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long chatId;

    /** open, closed или archived */
    @Column(nullable = false)
    private String status = "open";

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @OneToOne(optional = false)
    @JoinColumn(name = "event_id", unique = true)
    private Event event;

    @OneToMany(mappedBy = "chatRoom", cascade = CascadeType.ALL)
    @OrderBy("sentAt")
    private List<Message> messages = new ArrayList<>();

    public ChatRoom(Event event, LocalDateTime createdAt) {
        this.event = event;
        this.createdAt = createdAt;
    }

    public boolean isOpen() {
        return "open".equals(status);
    }
}