package daedalus.daedalusbet.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;


@Entity
@Table(name = "messages")
@IdClass(MessageId.class)
@Getter
@Setter
@NoArgsConstructor
public class Message {

    @Id
    @ManyToOne
    @JoinColumn(name = "chat_id")
    private ChatRoom chatRoom;

    @Id
    private Long messageId;

    @Column(nullable = false, length = 1000)
    private String content;

    @Column(nullable = false)
    private LocalDateTime sentAt;


    @ManyToOne(optional = false)
    @JoinColumn(name = "sender_id")
    private Customer sender;

    @ManyToOne
    @JoinColumn(name = "removed_by")
    private Employee removedBy;

    public Message(ChatRoom chatRoom, Long messageId, Customer sender, String content, LocalDateTime sentAt) {
        this.chatRoom = chatRoom;
        this.messageId = messageId;
        this.sender = sender;
        this.content = content;
        this.sentAt = sentAt;
    }

    public boolean isRemoved() {
        return removedBy != null;
    }
}
