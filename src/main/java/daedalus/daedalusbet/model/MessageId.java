package daedalus.daedalusbet.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MessageId implements Serializable {
    private Long chatRoom;
    private Long messageId;
}
