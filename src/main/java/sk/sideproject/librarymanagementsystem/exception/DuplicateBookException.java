package sk.sideproject.librarymanagementsystem.exception;

public class DuplicateBookException extends RuntimeException {

    public DuplicateBookException(String field) {
        super("A book with the same " + field + " already exists");
    }
}
