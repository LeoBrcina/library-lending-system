package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.service.dto.BookCopyCommand;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record BookCopyCreateRequest(

        @NotBlank(message = "Inventory code is required.")
        @Size(
                max = 100,
                message = "Inventory code must not exceed 100 characters."
        )
        String inventoryCode,

        @NotBlank(message = "Select a physical condition.")
        @Pattern(
                regexp = "NEW|GOOD|FAIR|POOR|DAMAGED",
                message = "Select a valid physical condition."
        )
        String copyCondition,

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
