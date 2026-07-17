package sk.sideproject.librarymanagementsystem.exception;

public class DuplicateBookException extends RuntimeException {

    private final String field;

    public DuplicateBookException(String field) {
        super("A book with the same " + field + " already exists");
        this.field = field.equalsIgnoreCase("ISBN") ? "isbn" : field;
    }

    public String getField() {
        return field;
    }
}
