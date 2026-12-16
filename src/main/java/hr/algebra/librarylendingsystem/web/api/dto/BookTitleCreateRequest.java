package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.service.dto.BookTitleCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(
        description = "Complete metadata for creating or updating a Book Title"
)
public record BookTitleCreateRequest(

        @Schema(
                description = "Required Book Title name",
                example = "Effective Java"
        )
        @NotBlank(message = "Title is required.")
        @Size(
                max = 255,
                message = "Title must not exceed 255 characters."
        )
        String title,

        @Schema(
                description = "Required author names",
                example = "Joshua Bloch"
        )
        @NotBlank(message = "Authors are required.")
        @Size(
                max = 500,
                message = "Authors must not exceed 500 characters."
        )
        String authors,

        @Schema(
                description = "Optional ISBN",
                example = "9780134685991"
        )
        @Size(
                max = 20,
                message = "ISBN must not exceed 20 characters."
        )
        String isbn,

        @Schema(
                description = "Optional publisher name",
                example = "Addison-Wesley"
        )
        @Size(
                max = 255,
                message = "Publisher must not exceed 255 characters."
        )
        String publisher,

        @Schema(
                description = "Optional publication year between 1450 and 2200",
                example = "2018"
        )
        @Min(
                value = 1450,
                message = "Publication year must be 1450 or later."
        )
        @Max(
                value = 2200,
                message = "Publication year must not exceed 2200."
        )
        Integer publicationYear,

        @Schema(
                description = "Optional description of the book",
                example = "A guide to effective Java programming."
        )
        String description,

        @Schema(
                description = """
                        Required, nonempty list of existing category IDs.
                        Each identifier must be positive.
                        The primary category must also appear in this list.
                        """,
                example = "[5, 8]"
        )
        @NotEmpty(message = "Select at least one category.")
        List<
                @NotNull(message = "Category ID is required.")
                @Positive(message = "Category ID must be positive.")
                        Long
                > categoryIds,

        @Schema(
                description = """
                        Required primary category ID.
                        Must be one of the selected categoryIds.
                        """,
                example = "5"
        )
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
