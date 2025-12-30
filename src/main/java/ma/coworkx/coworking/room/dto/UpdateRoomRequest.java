package ma.coworkx.coworking.room.dto;

import lombok.Data;

import ma.coworkx.coworking.room.RoomType;

import java.math.BigDecimal;

@Data
public class UpdateRoomRequest {
    private String name;

    private RoomType type;

    private Integer capacity;

    private BigDecimal pricePerHour;

    private Long coworkingSpaceId;
}
