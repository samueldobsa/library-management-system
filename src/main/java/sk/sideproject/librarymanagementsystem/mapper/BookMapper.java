package sk.sideproject.librarymanagementsystem.mapper;

import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;
import sk.sideproject.librarymanagementsystem.dto.BookCopyResponse;
import sk.sideproject.librarymanagementsystem.dto.BookDetailResponse;
import sk.sideproject.librarymanagementsystem.dto.BookPageResponse;
import sk.sideproject.librarymanagementsystem.dto.BookSummaryResponse;
import sk.sideproject.librarymanagementsystem.entity.Book;
import sk.sideproject.librarymanagementsystem.entity.BookCopy;

import java.util.List;

@Component
public class BookMapper {

    public BookSummaryResponse toSummary(Book book) {
        return new BookSummaryResponse(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getIsbn(),
                book.getPublishedYear()
        );
    }

    public BookDetailResponse toDetail(Book book) {
        List<BookCopyResponse> copies = book.getCopies().stream()
                .map(this::toCopy)
                .toList();
        return new BookDetailResponse(
                book.getId(),
                book.getTitle(),
                book.getAuthor(),
                book.getIsbn(),
                book.getPublishedYear(),
                copies
        );
    }

    public BookCopyResponse toCopy(BookCopy copy) {
        return new BookCopyResponse(copy.getId(), copy.isAvailable());
    }

    public BookPageResponse toPage(Page<Book> books) {
        return new BookPageResponse(
                books.getContent().stream().map(this::toSummary).toList(),
                books.getNumber(),
                books.getSize(),
                books.getTotalElements(),
                books.getTotalPages(),
                books.isFirst(),
                books.isLast()
        );
    }
}
