package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.BookCopyService;
import hr.algebra.librarylendingsystem.service.dto.BookCopyDetails;
import hr.algebra.librarylendingsystem.service.exception.BookCopyNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.BookTitleNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.InvalidBookCopyException;
import hr.algebra.librarylendingsystem.web.api.ApiExceptionHandler;
import hr.algebra.librarylendingsystem.web.api.BookCopyApiController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookCopyApiController.class)
@Import({
        WebSecurityConfig.class,
        ApiExceptionHandler.class
})
class BookCopyApiLifecycleControllerTests {

    private static final String COPY_URL =
            "/api/v1/book-titles/10/copies/21";

    private static final String RELEASE_URL =
            COPY_URL + "/release";

    private static final String WITHDRAW_URL =
            COPY_URL + "/withdraw";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookCopyService bookCopyService;

    // Release from maintenance

    @Test
    void librarianCanReleaseRepairedCopy() throws Exception {
        when(bookCopyService.releaseFromMaintenance(10L, 21L))
                .thenReturn(copy("GOOD", "AVAILABLE"));

        librarianPost(RELEASE_URL)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id").value(21))
                .andExpect(jsonPath("$.bookTitleId").value(10))
                .andExpect(jsonPath("$.inventoryCode")
                        .value("LIB-REST-001"))
                .andExpect(jsonPath("$.copyCondition")
                        .value("GOOD"))
                .andExpect(jsonPath("$.status")
                        .value("AVAILABLE"))
                .andExpect(jsonPath("$.acquiredAt")
                        .value("2026-11-12"));

        verify(bookCopyService)
                .releaseFromMaintenance(10L, 21L);
    }

    @Test
    void administratorCanReleaseRepairedCopy() throws Exception {
        when(bookCopyService.releaseFromMaintenance(10L, 21L))
                .thenReturn(copy("FAIR", "AVAILABLE"));

        mockMvc.perform(
                        post(RELEASE_URL)
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("AVAILABLE"));
    }

    @Test
    void anonymousVisitorCannotReleaseCopy() throws Exception {
        mockMvc.perform(post(RELEASE_URL).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void memberCannotReleaseCopy() throws Exception {
        mockMvc.perform(
                        post(RELEASE_URL)
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void maintenanceReleaseRequiresCsrf() throws Exception {
        mockMvc.perform(
                        post(RELEASE_URL)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void releaseFromMissingTitleReturns404() throws Exception {
        when(bookCopyService.releaseFromMaintenance(999L, 21L))
                .thenThrow(new BookTitleNotFoundException(999L));

        librarianPost(
                "/api/v1/book-titles/999/copies/21/release"
        )
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title")
                        .value("Book title not found"));
    }

    @Test
    void releaseOfMissingCopyReturns404() throws Exception {
        when(bookCopyService.releaseFromMaintenance(10L, 999L))
                .thenThrow(new BookCopyNotFoundException(999L));

        librarianPost(
                "/api/v1/book-titles/10/copies/999/release"
        )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail")
                        .value("Book copy not found: 999"));
    }

    @Test
    void copyOutsideMaintenanceCannotBeReleased()
            throws Exception {

        String message =
                "Only copies in maintenance can be released.";

        when(bookCopyService.releaseFromMaintenance(10L, 21L))
                .thenThrow(new InvalidBookCopyException(message));

        librarianPost(RELEASE_URL)
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(message));
    }

    @Test
    void damagedCopyCannotBeReleased() throws Exception {
        String message =
                "The copy must be in NEW, GOOD or FAIR condition " +
                        "before it can be released.";

        when(bookCopyService.releaseFromMaintenance(10L, 21L))
                .thenThrow(new InvalidBookCopyException(message));

        librarianPost(RELEASE_URL)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(message));
    }

    @Test
    void malformedReleaseCopyIdReturns400() throws Exception {
        librarianPost(
                "/api/v1/book-titles/10/copies/invalid/release"
        )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookCopyService);
    }

    // Withdrawal

    @Test
    void librarianCanWithdrawCopy() throws Exception {
        when(bookCopyService.withdraw(10L, 21L))
                .thenReturn(copy("FAIR", "WITHDRAWN"));

        librarianPost(WITHDRAW_URL)
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_JSON
                ))
                .andExpect(jsonPath("$.id").value(21))
                .andExpect(jsonPath("$.bookTitleId").value(10))
                .andExpect(jsonPath("$.copyCondition")
                        .value("FAIR"))
                .andExpect(jsonPath("$.status")
                        .value("WITHDRAWN"));

        verify(bookCopyService).withdraw(10L, 21L);
    }

    @Test
    void administratorCanWithdrawCopy() throws Exception {
        when(bookCopyService.withdraw(10L, 21L))
                .thenReturn(copy("GOOD", "WITHDRAWN"));

        mockMvc.perform(
                        post(WITHDRAW_URL)
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                                .with(csrf())
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("WITHDRAWN"));
    }

    @Test
    void alreadyWithdrawnCopyReturnsWithdrawnStatus()
            throws Exception {

        when(bookCopyService.withdraw(10L, 21L))
                .thenReturn(copy("GOOD", "WITHDRAWN"));

        librarianPost(WITHDRAW_URL)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status")
                        .value("WITHDRAWN"));
    }

    @Test
    void anonymousVisitorCannotWithdrawCopy() throws Exception {
        mockMvc.perform(post(WITHDRAW_URL).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void memberCannotWithdrawCopy() throws Exception {
        mockMvc.perform(
                        post(WITHDRAW_URL)
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void withdrawalRequiresCsrf() throws Exception {
        mockMvc.perform(
                        post(WITHDRAW_URL)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void wrongParentCopyCannotBeWithdrawn() throws Exception {
        when(bookCopyService.withdraw(11L, 21L))
                .thenThrow(new BookCopyNotFoundException(21L));

        librarianPost(
                "/api/v1/book-titles/11/copies/21/withdraw"
        )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail")
                        .value("Book copy not found: 21"));
    }

    @Test
    void activeLoanPreventsWithdrawal() throws Exception {
        String message =
                "Cannot withdraw a copy with an active loan " +
                        "or reservation allocation.";

        when(bookCopyService.withdraw(10L, 21L))
                .thenThrow(new InvalidBookCopyException(message));

        librarianPost(WITHDRAW_URL)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(message));
    }

    @Test
    void malformedWithdrawalParentIdReturns400()
            throws Exception {

        librarianPost(
                "/api/v1/book-titles/invalid/copies/21/withdraw"
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookCopyService);
    }

    // Permanent deletion

    @Test
    void librarianCanDeleteUnusedCopy() throws Exception {
        librarianDelete(COPY_URL)
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(bookCopyService).delete(10L, 21L);
    }

    @Test
    void administratorCanDeleteUnusedCopy() throws Exception {
        mockMvc.perform(
                        delete(COPY_URL)
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                                .with(csrf())
                )
                .andExpect(status().isNoContent());

        verify(bookCopyService).delete(10L, 21L);
    }

    @Test
    void anonymousVisitorCannotDeleteCopy() throws Exception {
        mockMvc.perform(delete(COPY_URL).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void memberCannotDeleteCopy() throws Exception {
        mockMvc.perform(
                        delete(COPY_URL)
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void copyDeletionRequiresCsrf() throws Exception {
        mockMvc.perform(
                        delete(COPY_URL)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookCopyService);
    }

    @Test
    void deletingFromMissingTitleReturns404()
            throws Exception {

        doThrow(new BookTitleNotFoundException(999L))
                .when(bookCopyService)
                .delete(999L, 21L);

        librarianDelete(
                "/api/v1/book-titles/999/copies/21"
        )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title")
                        .value("Book title not found"));
    }

    @Test
    void deletingMissingCopyReturns404() throws Exception {
        doThrow(new BookCopyNotFoundException(999L))
                .when(bookCopyService)
                .delete(10L, 999L);

        librarianDelete(
                "/api/v1/book-titles/10/copies/999"
        )
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail")
                        .value("Book copy not found: 999"));
    }

    @Test
    void activeCirculationStatusPreventsDeletion()
            throws Exception {

        String message =
                "Cannot delete a copy with an active circulation status.";

        doThrow(new InvalidBookCopyException(message))
                .when(bookCopyService)
                .delete(10L, 21L);

        librarianDelete(COPY_URL)
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(message));
    }

    @Test
    void loanOrReservationHistoryPreventsDeletion()
            throws Exception {

        String message =
                "Cannot delete a copy with loan or reservation history. " +
                        "Withdraw the copy instead.";

        doThrow(new InvalidBookCopyException(message))
                .when(bookCopyService)
                .delete(10L, 21L);

        librarianDelete(COPY_URL)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(message));
    }

    @Test
    void malformedDeletionCopyIdReturns400()
            throws Exception {

        librarianDelete(
                "/api/v1/book-titles/10/copies/invalid"
        )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookCopyService);
    }

    private ResultActions librarianPost(
            String endpoint
    ) throws Exception {
        return mockMvc.perform(
                post(endpoint)
                        .with(user("librarian@library.test")
                                .roles("LIBRARIAN"))
                        .with(csrf())
        );
    }

    private ResultActions librarianDelete(
            String endpoint
    ) throws Exception {
        return mockMvc.perform(
                delete(endpoint)
                        .with(user("librarian@library.test")
                                .roles("LIBRARIAN"))
                        .with(csrf())
        );
    }

    private BookCopyDetails copy(
            String condition,
            String status
    ) {
        return new BookCopyDetails(
                21L,
                10L,
                "LIB-REST-001",
                condition,
                status,
                LocalDate.of(2026, 11, 12)
        );
    }
}
