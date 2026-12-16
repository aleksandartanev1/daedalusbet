package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.ChatRoom;
import daedalus.daedalusbet.model.Message;
import daedalus.daedalusbet.model.MessageId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MessageRepository extends JpaRepository<Message, MessageId> {

    @Query("select coalesce(max(m.messageId), 0) from Message m where m.chatRoom = :room")
    Long maxMessageId(ChatRoom room);

    List<Message> findTop12ByRemovedByIsNullOrderBySentAtDesc();

    List<Message> findByChatRoomAndMessageIdGreaterThanOrderByMessageId(ChatRoom room, Long messageId);

    @Query("select m.messageId from Message m where m.chatRoom = :room and m.removedBy is not null")
    List<Long> findRemovedIds(@Param("room") ChatRoom room);
}
