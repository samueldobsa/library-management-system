package sk.sideproject.librarymanagementsystem.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import sk.sideproject.librarymanagementsystem.dto.BookCopyResponse;
import sk.sideproject.librarymanagementsystem.dto.UpdateBookCopyRequest;
import sk.sideproject.librarymanagementsystem.exception.ApiError;
import sk.sideproject.librarymanagementsystem.service.BookCopyService;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/books/{bookId}/copies")
@Tag(name = "Book copies", description = "Manage physical copies of a book")
public class BookCopyController {

    private final BookCopyService bookCopyService;

    public BookCopyController(BookCopyService bookCopyService) {
        this.bookCopyService = bookCopyService;
    }

    @GetMapping
    @Operation(summary = "List book copies", description = "Returns all copies, both available and unavailable.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Copies returned"),
            @ApiResponse(responseCode = "404", description = "Book not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected internal error",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public List<BookCopyResponse> getCopies(@PathVariable Long bookId) {
        return bookCopyService.getCopies(bookId);
    }

    @PostMapping
    @Operation(summary = "Add a book copy", description = "Creates a new copy that is available by default.")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Copy created"),
            @ApiResponse(responseCode = "404", description = "Book not found",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected internal error",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public ResponseEntity<BookCopyResponse> addCopy(@PathVariable Long bookId) {
        BookCopyResponse created = bookCopyService.addCopy(bookId);
        URI location = URI.create("/api/books/" + bookId + "/copies/" + created.id());
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{copyId}")
    @Operation(summary = "Update copy availability",
            description = "Updates a copy only when it belongs to the book in the URL.")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Copy updated"),
            @ApiResponse(responseCode = "400", description = "Availability is missing",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "404", description = "Book or copy not found, or copy belongs to another book",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class))),
            @ApiResponse(responseCode = "500", description = "Unexpected internal error",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ApiError.class)))
    })
    public BookCopyResponse updateAvailability(@PathVariable Long bookId,
                                               @PathVariable Long copyId,
                                               @Valid @RequestBody UpdateBookCopyRequest request) {
        return bookCopyService.updateAvailability(bookId, copyId, request);
    }
}
