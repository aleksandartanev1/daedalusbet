package daedalus.daedalusbet.repository;

import daedalus.daedalusbet.model.ChatRoom;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChatRoomRepository extends JpaRepository<ChatRoom, Long> {
}
