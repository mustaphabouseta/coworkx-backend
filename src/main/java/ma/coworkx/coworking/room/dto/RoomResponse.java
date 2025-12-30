package ma.coworkx.coworking.room.dto;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

@Data
@Builder
public class RoomResponse {
    private Long id;
    private String name;
    private String type;
    private Integer capacity;
    private BigDecimal pricePerHour;
    private Long coworkingSpaceId;
}

