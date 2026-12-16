package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.service.dto.BookCopyDetails;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.LocalDate;

@Schema(description = "Physical Copy details and current circulation status")
public record BookCopyResponse(

        @Schema(
                description = "Unique Physical Copy identifier",
                example = "21"
        )
        Long id,

        @Schema(
                description = "Identifier of the parent Book Title",
                example = "10"
        )
        Long bookTitleId,

        @Schema(
                description = "Unique inventory code",
                example = "LIB-2026-001"
        )
        String inventoryCode,

        @Schema(
                description = "Current physical condition",
                allowableValues = {
                        "NEW",
                        "GOOD",
                        "FAIR",
                        "POOR",
                        "DAMAGED"
                },
                example = "GOOD"
        )
        String copyCondition,

        @Schema(
                description = """
                        Current circulation status, managed by the service.
                        It cannot be set directly in create or update requests.
                        """,
                allowableValues = {
                        "AVAILABLE",
                        "ON_LOAN",
                        "ON_HOLD",
                        "MAINTENANCE",
                        "WITHDRAWN"
                },
                example = "AVAILABLE"
        )
        String status,

        @Schema(
                description = "Acquisition date, when recorded",
                example = "2026-11-12"
        )
        LocalDate acquiredAt
) {

    public static BookCopyResponse from(
            BookCopyDetails details
    ) {
        return new BookCopyResponse(
                details.id(),
                details.bookTitleId(),
                details.inventoryCode(),
                details.copyCondition(),
                details.status(),
                details.acquiredAt()
        );
    }
}
