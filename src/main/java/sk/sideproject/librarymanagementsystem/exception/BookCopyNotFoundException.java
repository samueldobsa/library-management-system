package sk.sideproject.librarymanagementsystem.exception;

public class BookCopyNotFoundException extends RuntimeException {

    public BookCopyNotFoundException(Long id) {
        super("Book copy with id " + id + " was not found");
    }
}
