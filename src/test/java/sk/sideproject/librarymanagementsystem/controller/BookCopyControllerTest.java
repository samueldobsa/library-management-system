package sk.sideproject.librarymanagementsystem.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import sk.sideproject.librarymanagementsystem.dto.BookCopyResponse;
import sk.sideproject.librarymanagementsystem.dto.UpdateBookCopyRequest;
import sk.sideproject.librarymanagementsystem.exception.BookCopyMismatchException;
import sk.sideproject.librarymanagementsystem.exception.BookNotFoundException;
import sk.sideproject.librarymanagementsystem.exception.GlobalExceptionHandler;
import sk.sideproject.librarymanagementsystem.service.BookCopyService;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class BookCopyControllerTest {

    @Mock
    private BookCopyService bookCopyService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new BookCopyController(bookCopyService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void returnsAvailableAndUnavailableCopies() throws Exception {
        when(bookCopyService.getCopies(1L)).thenReturn(List.of(
                new BookCopyResponse(10L, true),
                new BookCopyResponse(11L, false)));

        mockMvc.perform(get("/api/books/1/copies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].available").value(true))
                .andExpect(jsonPath("$[1].available").value(false));
    }

    @Test
    void createsAvailableCopyWithoutRequestBody() throws Exception {
        when(bookCopyService.addCopy(1L)).thenReturn(new BookCopyResponse(10L, true));

        mockMvc.perform(post("/api/books/1/copies"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/books/1/copies/10"))
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void updatesCopyAvailabilityUsingPut() throws Exception {
        when(bookCopyService.updateAvailability(eq(1L), eq(10L), any(UpdateBookCopyRequest.class)))
                .thenReturn(new BookCopyResponse(10L, false));

        mockMvc.perform(put("/api/books/1/copies/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));

        verify(bookCopyService).updateAvailability(eq(1L), eq(10L), any(UpdateBookCopyRequest.class));
    }

    @Test
    void requiresAvailabilityValue() throws Exception {
        mockMvc.perform(put("/api/books/1/copies/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.available").exists());
    }

    @Test
    void returnsNotFoundWhenBookDoesNotExist() throws Exception {
        when(bookCopyService.getCopies(99L)).thenThrow(new BookNotFoundException(99L));

        mockMvc.perform(get("/api/books/99/copies"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Book with id 99 was not found"));
    }

    @Test
    void returnsNotFoundWhenCopyBelongsToAnotherBook() throws Exception {
        when(bookCopyService.updateAvailability(eq(1L), eq(10L), any(UpdateBookCopyRequest.class)))
                .thenThrow(new BookCopyMismatchException(10L, 1L));

        mockMvc.perform(put("/api/books/1/copies/10")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"available\":false}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value(
                        "Book copy with id 10 does not belong to book with id 1"));
    }
}
