package ma.coworkx.coworking.space.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class CreateSpaceRequest {
    @NotBlank(message = "Space name is required")
    private String name;

    private String address;
}
