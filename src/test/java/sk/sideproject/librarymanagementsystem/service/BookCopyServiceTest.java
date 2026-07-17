package sk.sideproject.librarymanagementsystem.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import sk.sideproject.librarymanagementsystem.dto.BookCopyResponse;
import sk.sideproject.librarymanagementsystem.dto.UpdateBookCopyRequest;
import sk.sideproject.librarymanagementsystem.entity.Book;
import sk.sideproject.librarymanagementsystem.entity.BookCopy;
import sk.sideproject.librarymanagementsystem.exception.BookCopyMismatchException;
import sk.sideproject.librarymanagementsystem.exception.BookCopyNotFoundException;
import sk.sideproject.librarymanagementsystem.exception.BookNotFoundException;
import sk.sideproject.librarymanagementsystem.mapper.BookMapper;
import sk.sideproject.librarymanagementsystem.repository.BookCopyRepository;
import sk.sideproject.librarymanagementsystem.repository.BookRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookCopyServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private BookCopyRepository bookCopyRepository;

    private BookCopyService bookCopyService;

    @BeforeEach
    void setUp() {
        bookCopyService = new BookCopyService(bookRepository, bookCopyRepository, new BookMapper());
    }

    @Test
    void returnsAllCopiesForBook() {
        Book book = book(1L);
        BookCopy available = copy(10L, book, true);
        BookCopy unavailable = copy(11L, book, false);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(bookCopyRepository.findAllByBookIdOrderByIdAsc(1L))
                .thenReturn(List.of(available, unavailable));

        List<BookCopyResponse> result = bookCopyService.getCopies(1L);

        assertThat(result).extracting(BookCopyResponse::available).containsExactly(true, false);
    }

    @Test
    void createsAvailableCopyByDefault() {
        Book book = book(1L);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(bookCopyRepository.save(any(BookCopy.class))).thenAnswer(invocation -> {
            BookCopy copy = invocation.getArgument(0);
            ReflectionTestUtils.setField(copy, "id", 10L);
            return copy;
        });

        BookCopyResponse result = bookCopyService.addCopy(1L);

        assertThat(result.id()).isEqualTo(10L);
        assertThat(result.available()).isTrue();
    }

    @Test
    void updatesAvailability() {
        Book book = book(1L);
        BookCopy copy = copy(10L, book, true);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));
        when(bookCopyRepository.findById(10L)).thenReturn(Optional.of(copy));

        BookCopyResponse result = bookCopyService.updateAvailability(
                1L, 10L, new UpdateBookCopyRequest(false));

        assertThat(result.available()).isFalse();
        assertThat(copy.isAvailable()).isFalse();
    }

    @Test
    void rejectsMissingBook() {
        when(bookRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookCopyService.addCopy(99L))
                .isInstanceOf(BookNotFoundException.class);
    }

    @Test
    void rejectsMissingCopy() {
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book(1L)));
        when(bookCopyRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookCopyService.updateAvailability(
                1L, 99L, new UpdateBookCopyRequest(false)))
                .isInstanceOf(BookCopyNotFoundException.class);
    }

    @Test
    void rejectsCopyBelongingToAnotherBook() {
        Book requestedBook = book(1L);
        Book otherBook = book(2L);
        BookCopy copy = copy(10L, otherBook, true);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(requestedBook));
        when(bookCopyRepository.findById(10L)).thenReturn(Optional.of(copy));

        assertThatThrownBy(() -> bookCopyService.updateAvailability(
                1L, 10L, new UpdateBookCopyRequest(false)))
                .isInstanceOf(BookCopyMismatchException.class)
                .hasMessageContaining("does not belong");
        verify(bookCopyRepository).findById(10L);
    }

    private Book book(Long id) {
        Book book = new Book("Title " + id, "Author", "9780132350884", 2008);
        ReflectionTestUtils.setField(book, "id", id);
        return book;
    }

    private BookCopy copy(Long id, Book book, boolean available) {
        BookCopy copy = new BookCopy(book);
        ReflectionTestUtils.setField(copy, "id", id);
        copy.setAvailable(available);
        return copy;
    }
}
