package sk.sideproject.librarymanagementsystem.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.servlet.view.InternalResourceViewResolver;
import sk.sideproject.librarymanagementsystem.dto.BookCopyResponse;
import sk.sideproject.librarymanagementsystem.dto.BookDetailResponse;
import sk.sideproject.librarymanagementsystem.dto.BookPageResponse;
import sk.sideproject.librarymanagementsystem.dto.BookSummaryResponse;
import sk.sideproject.librarymanagementsystem.dto.CreateBookRequest;
import sk.sideproject.librarymanagementsystem.dto.UpdateBookCopyRequest;
import sk.sideproject.librarymanagementsystem.dto.UpdateBookRequest;
import sk.sideproject.librarymanagementsystem.exception.BookNotFoundException;
import sk.sideproject.librarymanagementsystem.exception.DuplicateBookException;
import sk.sideproject.librarymanagementsystem.service.BookCopyService;
import sk.sideproject.librarymanagementsystem.service.BookService;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@ExtendWith(MockitoExtension.class)
class BookViewControllerTest {

    @Mock
    private BookService bookService;

    @Mock
    private BookCopyService bookCopyService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        InternalResourceViewResolver viewResolver = new InternalResourceViewResolver();
        viewResolver.setPrefix("/WEB-INF/views/");
        viewResolver.setSuffix(".html");
        mockMvc = MockMvcBuilders.standaloneSetup(new BookViewController(bookService, bookCopyService))
                .setValidator(validator)
                .setViewResolvers(viewResolver)
                .build();
    }

    @Test
    void displaysPaginatedBookList() throws Exception {
        BookSummaryResponse book = new BookSummaryResponse(
                1L, "Clean Code", "Robert C. Martin", "9780132350884", 2008);
        BookPageResponse page = new BookPageResponse(List.of(book), 1, 5, 6, 2, false, true);
        when(bookService.getBooks(1, 5, "author", "desc")).thenReturn(page);

        mockMvc.perform(get("/books")
                        .param("page", "1")
                        .param("size", "5")
                        .param("sortBy", "author")
                        .param("sortDirection", "desc"))
                .andExpect(status().isOk())
                .andExpect(view().name("books/list"))
                .andExpect(model().attribute("books", page))
                .andExpect(model().attribute("sortBy", "author"))
                .andExpect(model().attribute("sortDirection", "desc"));
    }

    @Test
    void displaysBookDetailWithCopies() throws Exception {
        BookDetailResponse book = detail(1L);
        when(bookService.getBook(1L)).thenReturn(book);

        mockMvc.perform(get("/books/1"))
                .andExpect(status().isOk())
                .andExpect(view().name("books/detail"))
                .andExpect(model().attribute("book", book));
    }

    @Test
    void displaysCreateForm() throws Exception {
        mockMvc.perform(get("/books/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("books/form"))
                .andExpect(model().attribute("editing", false))
                .andExpect(model().attributeExists("bookForm"));
    }

    @Test
    void createsBookAndRedirectsToDetail() throws Exception {
        when(bookService.createBook(any(CreateBookRequest.class))).thenReturn(detail(1L));

        mockMvc.perform(post("/books")
                        .param("title", "Clean Code")
                        .param("author", "Robert C. Martin")
                        .param("isbn", "978-0132350884")
                        .param("publishedYear", "2008"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books/1"))
                .andExpect(flash().attribute("successMessage", "Book created successfully."));

        verify(bookService).createBook(any(CreateBookRequest.class));
    }

    @Test
    void displaysCreateValidationErrorsNextToFields() throws Exception {
        mockMvc.perform(post("/books")
                        .param("title", " ")
                        .param("author", "")
                        .param("isbn", "123")
                        .param("publishedYear", "2999"))
                .andExpect(status().isOk())
                .andExpect(view().name("books/form"))
                .andExpect(model().attributeHasFieldErrors(
                        "bookForm", "title", "author", "isbn", "publishedYear"));

        verify(bookService, never()).createBook(any());
    }

    @Test
    void displaysDuplicateIsbnAsFieldError() throws Exception {
        when(bookService.createBook(any(CreateBookRequest.class)))
                .thenThrow(new DuplicateBookException("ISBN"));

        mockMvc.perform(post("/books")
                        .param("title", "Clean Code")
                        .param("author", "Robert C. Martin")
                        .param("isbn", "978-0132350884")
                        .param("publishedYear", "2008"))
                .andExpect(status().isOk())
                .andExpect(view().name("books/form"))
                .andExpect(model().attributeHasFieldErrors("bookForm", "isbn"));
    }

    @Test
    void displaysPrepopulatedEditForm() throws Exception {
        when(bookService.getBook(1L)).thenReturn(detail(1L));

        MvcResult result = mockMvc.perform(get("/books/1/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("books/form"))
                .andExpect(model().attribute("editing", true))
                .andExpect(model().attribute("bookId", 1L))
                .andReturn();

        UpdateBookRequest form = (UpdateBookRequest) result.getModelAndView().getModel().get("bookForm");
        assertThat(form.getTitle()).isEqualTo("Clean Code");
        assertThat(form.getAuthor()).isEqualTo("Robert C. Martin");
    }

    @Test
    void updatesBookAndRedirectsToDetail() throws Exception {
        mockMvc.perform(post("/books/1")
                        .param("title", "Clean Code, Second Edition")
                        .param("author", "Robert C. Martin")
                        .param("isbn", "978-0132350884")
                        .param("publishedYear", "2008"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books/1"))
                .andExpect(flash().attribute("successMessage", "Book updated successfully."));

        ArgumentCaptor<UpdateBookRequest> captor = ArgumentCaptor.forClass(UpdateBookRequest.class);
        verify(bookService).updateBook(eq(1L), captor.capture());
        assertThat(captor.getValue().getTitle()).isEqualTo("Clean Code, Second Edition");
    }

    @Test
    void deletesBookAndRedirectsToList() throws Exception {
        mockMvc.perform(post("/books/1/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books"))
                .andExpect(flash().attribute("successMessage", "Book deleted successfully."));

        verify(bookService).deleteBook(1L);
    }

    @Test
    void addsBookCopyAndRedirectsToDetail() throws Exception {
        mockMvc.perform(post("/books/1/copies"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books/1"))
                .andExpect(flash().attribute("successMessage", "Book copy added successfully."));

        verify(bookCopyService).addCopy(1L);
    }

    @Test
    void updatesCopyAvailabilityAndRedirectsToDetail() throws Exception {
        mockMvc.perform(post("/books/1/copies/10/availability")
                        .param("available", "false"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/books/1"))
                .andExpect(flash().attribute("successMessage", "Copy availability updated."));

        verify(bookCopyService).updateAvailability(1L, 10L, new UpdateBookCopyRequest(false));
    }

    @Test
    void rendersHtmlNotFoundPage() throws Exception {
        when(bookService.getBook(99L)).thenThrow(new BookNotFoundException(99L));

        mockMvc.perform(get("/books/99"))
                .andExpect(status().isNotFound())
                .andExpect(view().name("error"))
                .andExpect(model().attribute("status", 404))
                .andExpect(model().attribute("message", "Book with id 99 was not found"));
    }

    private BookDetailResponse detail(Long id) {
        return new BookDetailResponse(
                id,
                "Clean Code",
                "Robert C. Martin",
                "9780132350884",
                2008,
                List.of(new BookCopyResponse(10L, true))
        );
    }
}
