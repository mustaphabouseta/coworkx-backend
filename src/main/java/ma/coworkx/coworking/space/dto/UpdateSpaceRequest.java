package ma.coworkx.coworking.space.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class UpdateSpaceRequest {
    @NotBlank(message = "Space name is required")
    private String name;

    private String address;
}
