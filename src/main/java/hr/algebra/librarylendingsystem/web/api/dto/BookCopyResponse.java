package hr.algebra.librarylendingsystem.web.api.dto;

import hr.algebra.librarylendingsystem.service.dto.BookCopyDetails;

import java.time.LocalDate;

public record BookCopyResponse(
        Long id,
        Long bookTitleId,
        String inventoryCode,
        String copyCondition,
        String status,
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
