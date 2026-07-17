package sk.sideproject.librarymanagementsystem.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;
import sk.sideproject.librarymanagementsystem.dto.BookDetailResponse;
import sk.sideproject.librarymanagementsystem.dto.BookPageResponse;
import sk.sideproject.librarymanagementsystem.dto.CreateBookRequest;
import sk.sideproject.librarymanagementsystem.dto.UpdateBookRequest;
import sk.sideproject.librarymanagementsystem.entity.Book;
import sk.sideproject.librarymanagementsystem.exception.BookNotFoundException;
import sk.sideproject.librarymanagementsystem.exception.DuplicateBookException;
import sk.sideproject.librarymanagementsystem.mapper.BookMapper;
import sk.sideproject.librarymanagementsystem.repository.BookRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    private BookService bookService;

    @BeforeEach
    void setUp() {
        bookService = new BookService(bookRepository, new BookMapper());
    }

    @Test
    void createsBookAndNormalizesInput() {
        when(bookRepository.save(any(Book.class))).thenAnswer(invocation -> invocation.getArgument(0));

        BookDetailResponse result = bookService.createBook(new CreateBookRequest(
                "  Effective Java  ", "  Joshua Bloch ", "978-0-13-468599-1", 2018));

        ArgumentCaptor<Book> captor = ArgumentCaptor.forClass(Book.class);
        verify(bookRepository).save(captor.capture());
        assertThat(captor.getValue().getTitle()).isEqualTo("Effective Java");
        assertThat(captor.getValue().getAuthor()).isEqualTo("Joshua Bloch");
        assertThat(captor.getValue().getIsbn()).isEqualTo("9780134685991");
        assertThat(result.isbn()).isEqualTo("9780134685991");
    }

    @Test
    void rejectsDuplicateTitle() {
        when(bookRepository.existsByTitle("Clean Code")).thenReturn(true);

        assertThatThrownBy(() -> bookService.createBook(
                new CreateBookRequest("Clean Code", "Robert C. Martin", "9780132350884", 2008)))
                .isInstanceOf(DuplicateBookException.class)
                .hasMessageContaining("title");
        verify(bookRepository, never()).save(any());
    }

    @Test
    void rejectsDuplicateNormalizedIsbn() {
        when(bookRepository.existsByIsbn("9780132350884")).thenReturn(true);

        assertThatThrownBy(() -> bookService.createBook(
                new CreateBookRequest("Clean Code", "Robert C. Martin", "978-0132350884", 2008)))
                .isInstanceOf(DuplicateBookException.class)
                .hasMessageContaining("ISBN");
    }

    @Test
    void returnsPaginatedAndSortedBooks() {
        Book book = book(1L, "Clean Code", "Robert C. Martin", "9780132350884", 2008);
        when(bookRepository.findAll(any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(book), Pageable.ofSize(5).withPage(2), 11));

        BookPageResponse result = bookService.getBooks(2, 5, "author", "desc");

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(bookRepository).findAll(captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(2);
        assertThat(captor.getValue().getPageSize()).isEqualTo(5);
        assertThat(captor.getValue().getSort().getOrderFor("author").getDirection()).isEqualTo(Sort.Direction.DESC);
        assertThat(result.content()).hasSize(1);
        assertThat(result.totalElements()).isEqualTo(11);
        assertThat(result.totalPages()).isEqualTo(3);
    }

    @Test
    void rejectsInvalidPaginationAndSorting() {
        assertThatThrownBy(() -> bookService.getBooks(-1, 20, "title", "asc"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> bookService.getBooks(0, 101, "title", "asc"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> bookService.getBooks(0, 20, "copies", "asc"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> bookService.getBooks(0, 20, "title", "sideways"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void returnsBookDetail() {
        Book book = book(1L, "Clean Code", "Robert C. Martin", "9780132350884", 2008);
        when(bookRepository.findDetailedById(1L)).thenReturn(Optional.of(book));

        BookDetailResponse result = bookService.getBook(1L);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.title()).isEqualTo("Clean Code");
        assertThat(result.copies()).isEmpty();
    }

    @Test
    void throwsWhenBookDoesNotExist() {
        when(bookRepository.findDetailedById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.getBook(99L))
                .isInstanceOf(BookNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void partiallyUpdatesOnlyPresentFields() {
        Book book = book(1L, "Old title", "Old author", "9780132350884", 2008);
        when(bookRepository.findDetailedById(1L)).thenReturn(Optional.of(book));
        UpdateBookRequest request = new UpdateBookRequest();
        request.setTitle("  New title ");
        request.setPublishedYear(2010);

        BookDetailResponse result = bookService.updateBook(1L, request);

        assertThat(result.title()).isEqualTo("New title");
        assertThat(result.publishedYear()).isEqualTo(2010);
        assertThat(result.author()).isEqualTo("Old author");
        assertThat(result.isbn()).isEqualTo("9780132350884");
    }

    @Test
    void updatesAndNormalizesOptionalAuthorAndIsbn() {
        Book book = book(1L, "Clean Code", "Old author", "9780132350884", 2008);
        when(bookRepository.findDetailedById(1L)).thenReturn(Optional.of(book));
        UpdateBookRequest request = new UpdateBookRequest();
        request.setAuthor("  New author  ");
        request.setIsbn("978-0-13-468599-1");

        BookDetailResponse result = bookService.updateBook(1L, request);

        assertThat(result.author()).isEqualTo("New author");
        assertThat(result.isbn()).isEqualTo("9780134685991");
    }

    @Test
    void checksTitleAndIsbnUniquenessDuringUpdate() {
        Book book = book(1L, "Old title", "Author", "9780132350884", 2008);
        when(bookRepository.findDetailedById(1L)).thenReturn(Optional.of(book));
        when(bookRepository.existsByTitleAndIdNot("Taken title", 1L)).thenReturn(true);
        UpdateBookRequest titleRequest = new UpdateBookRequest();
        titleRequest.setTitle("Taken title");

        assertThatThrownBy(() -> bookService.updateBook(1L, titleRequest))
                .isInstanceOf(DuplicateBookException.class)
                .hasMessageContaining("title");

        when(bookRepository.existsByIsbnAndIdNot("9780134685991", 1L)).thenReturn(true);
        UpdateBookRequest isbnRequest = new UpdateBookRequest();
        isbnRequest.setIsbn("978-0-13-468599-1");

        assertThatThrownBy(() -> bookService.updateBook(1L, isbnRequest))
                .isInstanceOf(DuplicateBookException.class)
                .hasMessageContaining("ISBN");
    }

    @Test
    void deletesExistingBook() {
        Book book = book(1L, "Clean Code", "Robert C. Martin", "9780132350884", 2008);
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));

        bookService.deleteBook(1L);

        verify(bookRepository).delete(book);
    }

    @Test
    void rejectsDeletingMissingBook() {
        when(bookRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> bookService.deleteBook(1L))
                .isInstanceOf(BookNotFoundException.class);
        verify(bookRepository, never()).delete(any());
    }

    private Book book(Long id, String title, String author, String isbn, int year) {
        Book book = new Book(title, author, isbn, year);
        ReflectionTestUtils.setField(book, "id", id);
        return book;
    }
}
