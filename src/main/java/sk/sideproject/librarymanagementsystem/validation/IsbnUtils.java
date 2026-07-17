package sk.sideproject.librarymanagementsystem.validation;

import java.util.Locale;

public final class IsbnUtils {

    private IsbnUtils() {
    }

    public static String normalize(String isbn) {
        if (isbn == null) {
            return null;
        }
        return isbn.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
    }

    public static boolean isValid(String isbn) {
        String normalized = normalize(isbn);
        if (normalized == null) {
            return true;
        }
        return switch (normalized.length()) {
            case 10 -> isValidIsbn10(normalized);
            case 13 -> isValidIsbn13(normalized);
            default -> false;
        };
    }

    private static boolean isValidIsbn10(String isbn) {
        int sum = 0;
        for (int index = 0; index < 10; index++) {
            char character = isbn.charAt(index);
            int digit;
            if (index == 9 && character == 'X') {
                digit = 10;
            } else if (Character.isDigit(character)) {
                digit = character - '0';
            } else {
                return false;
            }
            sum += (10 - index) * digit;
        }
        return sum % 11 == 0;
    }

    private static boolean isValidIsbn13(String isbn) {
        int sum = 0;
        for (int index = 0; index < 13; index++) {
            char character = isbn.charAt(index);
            if (!Character.isDigit(character)) {
                return false;
            }
            int digit = character - '0';
            sum += digit * (index % 2 == 0 ? 1 : 3);
        }
        return sum % 10 == 0;
    }
}
