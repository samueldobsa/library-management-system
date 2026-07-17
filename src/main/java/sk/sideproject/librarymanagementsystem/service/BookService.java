package sk.sideproject.librarymanagementsystem.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sk.sideproject.librarymanagementsystem.dto.BookDetailResponse;
import sk.sideproject.librarymanagementsystem.dto.BookPageResponse;
import sk.sideproject.librarymanagementsystem.dto.CreateBookRequest;
import sk.sideproject.librarymanagementsystem.dto.UpdateBookRequest;
import sk.sideproject.librarymanagementsystem.entity.Book;
import sk.sideproject.librarymanagementsystem.exception.BookNotFoundException;
import sk.sideproject.librarymanagementsystem.exception.DuplicateBookException;
import sk.sideproject.librarymanagementsystem.mapper.BookMapper;
import sk.sideproject.librarymanagementsystem.repository.BookRepository;
import sk.sideproject.librarymanagementsystem.validation.IsbnUtils;

import java.util.Set;

@Service
public class BookService {

    public static final int MAX_PAGE_SIZE = 100;
    private static final Set<String> ALLOWED_SORT_FIELDS =
            Set.of("id", "title", "author", "isbn", "publishedYear");

    private final BookRepository bookRepository;
    private final BookMapper bookMapper;

    public BookService(BookRepository bookRepository, BookMapper bookMapper) {
        this.bookRepository = bookRepository;
        this.bookMapper = bookMapper;
    }

    @Transactional(readOnly = true)
    public BookPageResponse getBooks(int page, int size, String sortBy, String sortDirection) {
        if (page < 0) {
            throw new IllegalArgumentException("Page must not be negative");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Size must be between 1 and " + MAX_PAGE_SIZE);
        }
        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new IllegalArgumentException("Unsupported sort field");
        }

        Sort.Direction direction;
        try {
            direction = Sort.Direction.fromString(sortDirection);
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("Sort direction must be asc or desc");
        }

        Page<Book> books = bookRepository.findAll(PageRequest.of(page, size, Sort.by(direction, sortBy)));
        return bookMapper.toPage(books);
    }

    @Transactional
    public BookDetailResponse createBook(CreateBookRequest request) {
        String title = trim(request.title());
        String author = trim(request.author());
        String isbn = IsbnUtils.normalize(request.isbn());

        ensureUniqueForCreate(title, isbn);
        Book book = new Book(title, author, isbn, request.publishedYear());
        return bookMapper.toDetail(bookRepository.save(book));
    }

    @Transactional(readOnly = true)
    public BookDetailResponse getBook(Long id) {
        return bookMapper.toDetail(findDetailedBook(id));
    }

    @Transactional
    public BookDetailResponse updateBook(Long id, UpdateBookRequest request) {
        Book book = findDetailedBook(id);

        if (request.isTitlePresent()) {
            String title = trim(request.getTitle());
            if (!title.equals(book.getTitle()) && bookRepository.existsByTitleAndIdNot(title, id)) {
                throw new DuplicateBookException("title");
            }
            book.setTitle(title);
        }
        if (request.isAuthorPresent()) {
            book.setAuthor(trim(request.getAuthor()));
        }
        if (request.isIsbnPresent()) {
            String isbn = IsbnUtils.normalize(request.getIsbn());
            if (!isbn.equals(book.getIsbn()) && bookRepository.existsByIsbnAndIdNot(isbn, id)) {
                throw new DuplicateBookException("ISBN");
            }
            book.setIsbn(isbn);
        }
        if (request.isPublishedYearPresent()) {
            book.setPublishedYear(request.getPublishedYear());
        }

        return bookMapper.toDetail(book);
    }

    @Transactional
    public void deleteBook(Long id) {
        Book book = bookRepository.findById(id).orElseThrow(() -> new BookNotFoundException(id));
        bookRepository.delete(book);
    }

    private Book findDetailedBook(Long id) {
        return bookRepository.findDetailedById(id).orElseThrow(() -> new BookNotFoundException(id));
    }

    private void ensureUniqueForCreate(String title, String isbn) {
        if (bookRepository.existsByTitle(title)) {
            throw new DuplicateBookException("title");
        }
        if (bookRepository.existsByIsbn(isbn)) {
            throw new DuplicateBookException("ISBN");
        }
    }

    private String trim(String value) {
        return value.trim();
    }
}
