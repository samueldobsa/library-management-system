package sk.sideproject.librarymanagementsystem.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import sk.sideproject.librarymanagementsystem.dto.BookDetailResponse;
import sk.sideproject.librarymanagementsystem.dto.BookPageResponse;
import sk.sideproject.librarymanagementsystem.dto.BookSummaryResponse;
import sk.sideproject.librarymanagementsystem.dto.UpdateBookRequest;
import sk.sideproject.librarymanagementsystem.exception.BookNotFoundException;
import sk.sideproject.librarymanagementsystem.exception.DuplicateBookException;
import sk.sideproject.librarymanagementsystem.exception.GlobalExceptionHandler;
import sk.sideproject.librarymanagementsystem.service.BookService;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class BookControllerTest {

    @Mock
    private BookService bookService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new BookController(bookService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void listsBooksWithPaginationParameters() throws Exception {
        BookSummaryResponse book = new BookSummaryResponse(
                1L, "Clean Code", "Robert C. Martin", "9780132350884", 2008);
        when(bookService.getBooks(1, 5, "author", "desc"))
                .thenReturn(new BookPageResponse(List.of(book), 1, 5, 6, 2, false, true));

        mockMvc.perform(get("/api/books")
                        .param("page", "1")
                        .param("size", "5")
                        .param("sortBy", "author")
                        .param("sortDirection", "desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Clean Code"))
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.totalElements").value(6));

        verify(bookService).getBooks(1, 5, "author", "desc");
    }

    @Test
    void returnsBadRequestForInvalidPagination() throws Exception {
        when(bookService.getBooks(0, 101, "title", "asc"))
                .thenThrow(new IllegalArgumentException("Invalid size"));

        mockMvc.perform(get("/api/books").param("size", "101"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.path").value("/api/books"));
    }

    @Test
    void createsBookWithLocationHeader() throws Exception {
        BookDetailResponse created = detail(1L);
        when(bookService.createBook(any())).thenReturn(created);

        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Clean Code",
                                  "author": "Robert C. Martin",
                                  "isbn": "978-0132350884",
                                  "publishedYear": 2008
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/books/1"))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.isbn").value("9780132350884"));
    }

    @Test
    void rejectsInvalidBookRequest() throws Exception {
        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":" ","author":"","isbn":"123","publishedYear":2999}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Request validation failed"))
                .andExpect(jsonPath("$.fieldErrors.title").exists())
                .andExpect(jsonPath("$.fieldErrors.author").exists())
                .andExpect(jsonPath("$.fieldErrors.isbn").exists())
                .andExpect(jsonPath("$.fieldErrors.publishedYear").exists());
    }

    @Test
    void rejectsMalformedJson() throws Exception {
        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Malformed JSON request"));
    }

    @Test
    void returnsCreatedBookConflict() throws Exception {
        when(bookService.createBook(any())).thenThrow(new DuplicateBookException("ISBN"));

        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Another title","author":"Author","isbn":"9780132350884","publishedYear":2008}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"));
    }

    @Test
    void convertsDatabaseConstraintViolationToSafeConflict() throws Exception {
        when(bookService.createBook(any()))
                .thenThrow(new DataIntegrityViolationException("internal database detail"));

        mockMvc.perform(post("/api/books")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Clean Code","author":"Author","isbn":"9780132350884","publishedYear":2008}
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Data conflicts with an existing record"))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("database"))));
    }

    @Test
    void getsBookDetail() throws Exception {
        when(bookService.getBook(1L)).thenReturn(detail(1L));

        mockMvc.perform(get("/api/books/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Clean Code"))
                .andExpect(jsonPath("$.copies").isArray());
    }

    @Test
    void returnsNotFoundError() throws Exception {
        when(bookService.getBook(99L)).thenThrow(new BookNotFoundException(99L));

        mockMvc.perform(get("/api/books/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Book with id 99 was not found"))
                .andExpect(jsonPath("$.path").value("/api/books/99"));
    }

    @Test
    void partiallyUpdatesBookUsingPut() throws Exception {
        when(bookService.updateBook(eq(1L), any(UpdateBookRequest.class))).thenReturn(detail(1L));

        mockMvc.perform(put("/api/books/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Clean Code\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1));

        ArgumentCaptor<UpdateBookRequest> captor = ArgumentCaptor.forClass(UpdateBookRequest.class);
        verify(bookService).updateBook(eq(1L), captor.capture());
        assertThat(captor.getValue().isTitlePresent()).isTrue();
        assertThat(captor.getValue().isAuthorPresent()).isFalse();
    }

    @Test
    void rejectsExplicitNullDuringPartialUpdate() throws Exception {
        mockMvc.perform(put("/api/books/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"author\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.author").exists());
    }

    @Test
    void deletesBookWithNoContentResponse() throws Exception {
        doNothing().when(bookService).deleteBook(1L);

        mockMvc.perform(delete("/api/books/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(bookService).deleteBook(1L);
    }

    private BookDetailResponse detail(Long id) {
        return new BookDetailResponse(
                id, "Clean Code", "Robert C. Martin", "9780132350884", 2008, List.of());
    }
}
