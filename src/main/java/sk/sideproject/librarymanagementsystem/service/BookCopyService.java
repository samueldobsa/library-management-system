package sk.sideproject.librarymanagementsystem.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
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

@Service
public class BookCopyService {

    private final BookRepository bookRepository;
    private final BookCopyRepository bookCopyRepository;
    private final BookMapper bookMapper;

    public BookCopyService(BookRepository bookRepository, BookCopyRepository bookCopyRepository,
                           BookMapper bookMapper) {
        this.bookRepository = bookRepository;
        this.bookCopyRepository = bookCopyRepository;
        this.bookMapper = bookMapper;
    }

    @Transactional(readOnly = true)
    public List<BookCopyResponse> getCopies(Long bookId) {
        requireBook(bookId);
        return bookCopyRepository.findAllByBookIdOrderByIdAsc(bookId).stream()
                .map(bookMapper::toCopy)
                .toList();
    }

    @Transactional
    public BookCopyResponse addCopy(Long bookId) {
        Book book = requireBook(bookId);
        BookCopy copy = new BookCopy(book);
        return bookMapper.toCopy(bookCopyRepository.save(copy));
    }

    @Transactional
    public BookCopyResponse updateAvailability(Long bookId, Long copyId, UpdateBookCopyRequest request) {
        requireBook(bookId);
        BookCopy copy = bookCopyRepository.findById(copyId)
                .orElseThrow(() -> new BookCopyNotFoundException(copyId));
        if (!copy.getBook().getId().equals(bookId)) {
            throw new BookCopyMismatchException(copyId, bookId);
        }
        copy.setAvailable(request.available());
        return bookMapper.toCopy(copy);
    }

    private Book requireBook(Long bookId) {
        return bookRepository.findById(bookId).orElseThrow(() -> new BookNotFoundException(bookId));
    }
}
