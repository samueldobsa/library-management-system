package sk.sideproject.librarymanagementsystem.exception;

public class BookCopyMismatchException extends RuntimeException {

    public BookCopyMismatchException(Long copyId, Long bookId) {
        super("Book copy with id " + copyId + " does not belong to book with id " + bookId);
    }
}
