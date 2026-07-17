package sk.sideproject.librarymanagementsystem.dto;

import java.util.List;

public record BookPageResponse(
        List<BookSummaryResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages,
        boolean first,
        boolean last
) {
}
