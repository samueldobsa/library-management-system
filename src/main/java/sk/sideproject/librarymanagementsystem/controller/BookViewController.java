package sk.sideproject.librarymanagementsystem.controller;

import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import sk.sideproject.librarymanagementsystem.dto.BookDetailResponse;
import sk.sideproject.librarymanagementsystem.dto.BookPageResponse;
import sk.sideproject.librarymanagementsystem.dto.CreateBookRequest;
import sk.sideproject.librarymanagementsystem.dto.UpdateBookCopyRequest;
import sk.sideproject.librarymanagementsystem.dto.UpdateBookRequest;
import sk.sideproject.librarymanagementsystem.exception.BookCopyMismatchException;
import sk.sideproject.librarymanagementsystem.exception.BookCopyNotFoundException;
import sk.sideproject.librarymanagementsystem.exception.BookNotFoundException;
import sk.sideproject.librarymanagementsystem.exception.DuplicateBookException;
import sk.sideproject.librarymanagementsystem.service.BookCopyService;
import sk.sideproject.librarymanagementsystem.service.BookService;

@Controller
@RequestMapping("/books")
public class BookViewController {

    private final BookService bookService;
    private final BookCopyService bookCopyService;

    public BookViewController(BookService bookService, BookCopyService bookCopyService) {
        this.bookService = bookService;
        this.bookCopyService = bookCopyService;
    }

    @GetMapping
    public String listBooks(@RequestParam(defaultValue = "0") int page,
                            @RequestParam(defaultValue = "10") int size,
                            @RequestParam(defaultValue = "title") String sortBy,
                            @RequestParam(defaultValue = "asc") String sortDirection,
                            Model model) {
        BookPageResponse books = bookService.getBooks(page, size, sortBy, sortDirection);
        model.addAttribute("books", books);
        model.addAttribute("sortBy", sortBy);
        model.addAttribute("sortDirection", sortDirection);
        return "books/list";
    }

    @GetMapping("/{id}")
    public String bookDetail(@PathVariable Long id, Model model) {
        model.addAttribute("book", bookService.getBook(id));
        return "books/detail";
    }

    @GetMapping("/new")
    public String newBookForm(Model model) {
        CreateBookRequest form = new CreateBookRequest("", "", "", null);
        return prepareForm(model, form, false, null);
    }

    @PostMapping
    public String createBook(@Valid @ModelAttribute("bookForm") CreateBookRequest form,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return prepareForm(model, form, false, null);
        }

        try {
            BookDetailResponse created = bookService.createBook(form);
            redirectAttributes.addFlashAttribute("successMessage", "Book created successfully.");
            return "redirect:/books/" + created.id();
        } catch (DuplicateBookException exception) {
            bindingResult.rejectValue(exception.getField(), "duplicate", exception.getMessage());
        } catch (DataIntegrityViolationException exception) {
            bindingResult.reject("duplicate", "A book with the same title or ISBN already exists.");
        }
        return prepareForm(model, form, false, null);
    }

    @GetMapping("/{id}/edit")
    public String editBookForm(@PathVariable Long id, Model model) {
        BookDetailResponse book = bookService.getBook(id);
        UpdateBookRequest form = toUpdateRequest(book);
        return prepareForm(model, form, true, id);
    }

    @PostMapping("/{id}")
    public String updateBook(@PathVariable Long id,
                             @Valid @ModelAttribute("bookForm") UpdateBookRequest form,
                             BindingResult bindingResult,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return prepareForm(model, form, true, id);
        }

        try {
            bookService.updateBook(id, form);
            redirectAttributes.addFlashAttribute("successMessage", "Book updated successfully.");
            return "redirect:/books/" + id;
        } catch (DuplicateBookException exception) {
            bindingResult.rejectValue(exception.getField(), "duplicate", exception.getMessage());
        } catch (DataIntegrityViolationException exception) {
            bindingResult.reject("duplicate", "A book with the same title or ISBN already exists.");
        }
        return prepareForm(model, form, true, id);
    }

    @PostMapping("/{id}/delete")
    public String deleteBook(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        bookService.deleteBook(id);
        redirectAttributes.addFlashAttribute("successMessage", "Book deleted successfully.");
        return "redirect:/books";
    }

    @PostMapping("/{id}/copies")
    public String addCopy(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        bookCopyService.addCopy(id);
        redirectAttributes.addFlashAttribute("successMessage", "Book copy added successfully.");
        return "redirect:/books/" + id;
    }

    @PostMapping("/{bookId}/copies/{copyId}/availability")
    public String updateCopyAvailability(@PathVariable Long bookId,
                                         @PathVariable Long copyId,
                                         @RequestParam boolean available,
                                         RedirectAttributes redirectAttributes) {
        bookCopyService.updateAvailability(bookId, copyId, new UpdateBookCopyRequest(available));
        redirectAttributes.addFlashAttribute("successMessage", "Copy availability updated.");
        return "redirect:/books/" + bookId;
    }

    @ExceptionHandler({BookNotFoundException.class, BookCopyNotFoundException.class,
            BookCopyMismatchException.class})
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String handleNotFound(RuntimeException exception, Model model) {
        model.addAttribute("status", HttpStatus.NOT_FOUND.value());
        model.addAttribute("error", HttpStatus.NOT_FOUND.getReasonPhrase());
        model.addAttribute("message", exception.getMessage());
        return "error";
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public String handleBadRequest(IllegalArgumentException exception, Model model) {
        model.addAttribute("status", HttpStatus.BAD_REQUEST.value());
        model.addAttribute("error", HttpStatus.BAD_REQUEST.getReasonPhrase());
        model.addAttribute("message", exception.getMessage());
        return "error";
    }

    private String prepareForm(Model model, Object form, boolean editing, Long bookId) {
        model.addAttribute("bookForm", form);
        model.addAttribute("editing", editing);
        model.addAttribute("bookId", bookId);
        return "books/form";
    }

    private UpdateBookRequest toUpdateRequest(BookDetailResponse book) {
        UpdateBookRequest form = new UpdateBookRequest();
        form.setTitle(book.title());
        form.setAuthor(book.author());
        form.setIsbn(book.isbn());
        form.setPublishedYear(book.publishedYear());
        return form;
    }
}
