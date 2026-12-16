package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.service.dto.BookTitleCommand;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

public record BookTitleCreateRequest(

        @NotBlank(message = "Title is required.")
        @Size(
                max = 255,
                message = "Title must not exceed 255 characters."
        )
        String title,

        @NotBlank(message = "Authors are required.")
        @Size(
                max = 500,
                message = "Authors must not exceed 500 characters."
        )
        String authors,

        @Size(
                max = 20,
                message = "ISBN must not exceed 20 characters."
        )
        String isbn,

        @Size(
                max = 255,
                message = "Publisher must not exceed 255 characters."
        )
        String publisher,

        @Min(
                value = 1450,
                message = "Publication year must be 1450 or later."
        )
        @Max(
                value = 2200,
                message = "Publication year must not exceed 2200."
        )
        Integer publicationYear,

        String description,

        @NotEmpty(message = "Select at least one category.")
        List<
                @NotNull(message = "Category ID is required.")
                @Positive(message = "Category ID must be positive.")
                        Long
                > categoryIds,

        @NotNull(message = "Select a primary category.")
        @Positive(message = "Primary category ID must be positive.")
        Long primaryCategoryId

) {

    public BookTitleCommand toCommand() {
        return new BookTitleCommand(
                title,
                authors,
                isbn,
                publisher,
                publicationYear,
                description,
                categoryIds,
                primaryCategoryId
        );
    }
}
