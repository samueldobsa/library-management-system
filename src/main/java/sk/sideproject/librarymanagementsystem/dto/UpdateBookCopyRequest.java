package sk.sideproject.librarymanagementsystem.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

public record UpdateBookCopyRequest(
        @NotNull
        @Schema(example = "false")
        Boolean available
) {
}
