package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.service.dto.BookCopyCommand;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(
        description = "Editable metadata for creating or updating a Physical Copy"
)
public record BookCopyCreateRequest(

        @Schema(
                description = "Required inventory code, unique across all copies",
                example = "LIB-2026-001"
        )
        @NotBlank(message = "Inventory code is required.")
        @Size(
                max = 100,
                message = "Inventory code must not exceed 100 characters."
        )
        String inventoryCode,

        @Schema(
                description = """
                        Physical condition of the copy.
                        POOR and DAMAGED conditions require maintenance.
                        """,
                allowableValues = {
                        "NEW",
                        "GOOD",
                        "FAIR",
                        "POOR",
                        "DAMAGED"
                },
                example = "GOOD"
        )
        @NotBlank(message = "Select a physical condition.")
        @Pattern(
                regexp = "NEW|GOOD|FAIR|POOR|DAMAGED",
                message = "Select a valid physical condition."
        )
        String copyCondition,

        @Schema(
                description = "Optional acquisition date; cannot be in the future",
                example = "2026-11-12"
        )
        @PastOrPresent(
                message = "Acquisition date cannot be in the future."
        )
        LocalDate acquiredAt
) {

    public BookCopyCommand toCommand() {
        return new BookCopyCommand(
                inventoryCode,
                copyCondition,
                acquiredAt
        );
    }
}
