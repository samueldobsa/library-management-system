package sk.sideproject.librarymanagementsystem.dto;

public record BookSummaryResponse(
        Long id,
        String title,
        String author,
        String isbn,
        Integer publishedYear
) {
}
