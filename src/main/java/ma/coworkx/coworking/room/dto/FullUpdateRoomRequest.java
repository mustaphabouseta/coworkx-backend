package ma.coworkx.coworking.room.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.DecimalMin;
import lombok.Data;

import ma.coworkx.coworking.room.RoomType;

import java.math.BigDecimal;

@Data
public class FullUpdateRoomRequest {
    @NotBlank(message = "Room name is required")
    private String name;

    @NotNull(message = "Room type is required")
    private RoomType type;

    @NotNull(message = "Capacity is required")
    private Integer capacity;

    @NotNull(message = "Price per hour is required")
    @DecimalMin(value = "0.0", inclusive = true, message = "Price must be positive or zero")
    private BigDecimal pricePerHour;

    @NotNull(message = "Coworking space ID is required")
    private Long coworkingSpaceId;
}
