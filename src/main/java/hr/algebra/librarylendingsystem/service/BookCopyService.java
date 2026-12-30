package hr.algebra.librarylendingsystem.service;

import hr.algebra.librarylendingsystem.service.dto.BookCopyCommand;
import hr.algebra.librarylendingsystem.service.dto.BookCopyDetails;
import hr.algebra.librarylendingsystem.service.dto.PaginationCriteria;
import org.springframework.data.domain.Page;

import java.util.List;

public interface BookCopyService {

    BookCopyDetails create(
            Long bookTitleId,
            BookCopyCommand command
    );

    List<BookCopyDetails> findByBookTitleId(Long bookTitleId);

    Page<BookCopyDetails> findByBookTitleId(
            Long bookTitleId,
            PaginationCriteria criteria
    );

    BookCopyDetails findById(
            Long bookTitleId,
            Long copyId
    );

    BookCopyDetails update(
            Long bookTitleId,
            Long copyId,
            BookCopyCommand command
    );

    BookCopyDetails withdraw(
            Long bookTitleId,
            Long copyId
    );

    void delete(
            Long bookTitleId,
            Long copyId
    );

    BookCopyDetails releaseFromMaintenance(
            Long bookTitleId,
            Long copyId
    );
}