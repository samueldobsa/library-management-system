package sk.sideproject.librarymanagementsystem.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import sk.sideproject.librarymanagementsystem.validation.ValidBookUpdate;

@ValidBookUpdate
public class UpdateBookRequest {

    private String title;
    private String author;
    private String isbn;
    private Integer publishedYear;
    private boolean titlePresent;
    private boolean authorPresent;
    private boolean isbnPresent;
    private boolean publishedYearPresent;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
        this.titlePresent = true;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
        this.authorPresent = true;
    }

    public String getIsbn() {
        return isbn;
    }

    public void setIsbn(String isbn) {
        this.isbn = isbn;
        this.isbnPresent = true;
    }

    public Integer getPublishedYear() {
        return publishedYear;
    }

    public void setPublishedYear(Integer publishedYear) {
        this.publishedYear = publishedYear;
        this.publishedYearPresent = true;
    }

    @Schema(hidden = true)
    public boolean isTitlePresent() {
        return titlePresent;
    }

    @Schema(hidden = true)
    public boolean isAuthorPresent() {
        return authorPresent;
    }

    @Schema(hidden = true)
    public boolean isIsbnPresent() {
        return isbnPresent;
    }

    @Schema(hidden = true)
    public boolean isPublishedYearPresent() {
        return publishedYearPresent;
    }
}
