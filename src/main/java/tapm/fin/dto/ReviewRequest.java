package tapm.fin.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ReviewRequest(
        @NotBlank(message = "sourceUrl is required")
        @NotNull(message = "sourceUrl cannot be null")
        String sourceUrl
) {
}

