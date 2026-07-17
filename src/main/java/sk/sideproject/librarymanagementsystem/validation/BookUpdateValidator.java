package sk.sideproject.librarymanagementsystem.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import sk.sideproject.librarymanagementsystem.dto.UpdateBookRequest;

import java.time.Year;

public class BookUpdateValidator implements ConstraintValidator<ValidBookUpdate, UpdateBookRequest> {

    @Override
    public boolean isValid(UpdateBookRequest request, ConstraintValidatorContext context) {
        if (request == null) {
            return true;
        }

        boolean valid = true;
        context.disableDefaultConstraintViolation();

        if (request.isTitlePresent()
                && (request.getTitle() == null || request.getTitle().isBlank() || request.getTitle().length() > 200)) {
            addViolation(context, "title", "must not be blank and must contain at most 200 characters");
            valid = false;
        }
        if (request.isAuthorPresent()
                && (request.getAuthor() == null || request.getAuthor().isBlank() || request.getAuthor().length() > 200)) {
            addViolation(context, "author", "must not be blank and must contain at most 200 characters");
            valid = false;
        }
        if (request.isIsbnPresent()
                && (request.getIsbn() == null || request.getIsbn().isBlank()
                || request.getIsbn().length() > 32 || !IsbnUtils.isValid(request.getIsbn()))) {
            addViolation(context, "isbn", "must be a valid ISBN-10 or ISBN-13");
            valid = false;
        }
        if (request.isPublishedYearPresent()
                && (request.getPublishedYear() == null || request.getPublishedYear() <= 0
                || request.getPublishedYear() > Year.now().getValue())) {
            addViolation(context, "publishedYear", "must be greater than zero and not in the future");
            valid = false;
        }
        return valid;
    }

    private void addViolation(ConstraintValidatorContext context, String property, String message) {
        context.buildConstraintViolationWithTemplate(message)
                .addPropertyNode(property)
                .addConstraintViolation();
    }
}
