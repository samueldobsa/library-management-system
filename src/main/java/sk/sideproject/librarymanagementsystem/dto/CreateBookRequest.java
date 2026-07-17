package sk.sideproject.librarymanagementsystem.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import sk.sideproject.librarymanagementsystem.validation.ValidIsbn;
import sk.sideproject.librarymanagementsystem.validation.ValidPublishedYear;

public record CreateBookRequest(
        @NotBlank @Size(max = 200)
        @Schema(example = "Clean Code")
        String title,

        @NotBlank @Size(max = 200)
        @Schema(example = "Robert C. Martin")
        String author,

        @NotBlank @Size(max = 32) @ValidIsbn
        @Schema(example = "978-0132350884")
        String isbn,

        @NotNull @ValidPublishedYear
        @Schema(example = "2008")
        Integer publishedYear
) {
}
