package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.security.WebSecurityConfig;
import hr.algebra.librarylendingsystem.service.BookTitleService;
import hr.algebra.librarylendingsystem.service.exception.BookTitleNotFoundException;
import hr.algebra.librarylendingsystem.service.exception.InvalidBookTitleException;
import hr.algebra.librarylendingsystem.web.api.ApiExceptionHandler;
import hr.algebra.librarylendingsystem.web.api.BookTitleApiController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(BookTitleApiController.class)
@Import({
        WebSecurityConfig.class,
        ApiExceptionHandler.class
})
class BookTitleApiLifecycleControllerTests {

    private static final String DEACTIVATE_ENDPOINT =
            "/api/v1/book-titles/42/deactivate";

    private static final String DELETE_ENDPOINT =
            "/api/v1/book-titles/42";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private BookTitleService bookTitleService;

    // Deactivation

    @Test
    void librarianCanDeactivateBookTitle()
            throws Exception {

        mockMvc.perform(
                        post(DEACTIVATE_ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                )
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(bookTitleService).deactivate(42L);
    }

    @Test
    void administratorCanDeactivateBookTitle()
            throws Exception {

        mockMvc.perform(
                        post(DEACTIVATE_ENDPOINT)
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                                .with(csrf())
                )
                .andExpect(status().isNoContent());

        verify(bookTitleService).deactivate(42L);
    }

    @Test
    void anonymousVisitorCannotDeactivateBookTitle()
            throws Exception {

        mockMvc.perform(
                        post(DEACTIVATE_ENDPOINT)
                                .with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(bookTitleService);
    }

    @Test
    void memberCannotDeactivateBookTitle()
            throws Exception {

        mockMvc.perform(
                        post(DEACTIVATE_ENDPOINT)
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookTitleService);
    }

    @Test
    void deactivationWithoutCsrfIsForbidden()
            throws Exception {

        mockMvc.perform(
                        post(DEACTIVATE_ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookTitleService);
    }

    @Test
    void missingBookTitleCannotBeDeactivated()
            throws Exception {

        doThrow(new BookTitleNotFoundException(999L))
                .when(bookTitleService)
                .deactivate(999L);

        mockMvc.perform(
                        post("/api/v1/book-titles/999/deactivate")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                )
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title")
                        .value("Book title not found"))
                .andExpect(jsonPath("$.detail")
                        .value("Book title not found: 999"));

        verify(bookTitleService).deactivate(999L);
    }

    @Test
    void alreadyInactiveBookTitleProducesConflict()
            throws Exception {

        doThrow(new InvalidBookTitleException(
                "Book title is already inactive."
        )).when(bookTitleService).deactivate(42L);

        mockMvc.perform(
                        post(DEACTIVATE_ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                )
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail")
                        .value("Book title is already inactive."));

        verify(bookTitleService).deactivate(42L);
    }

    @Test
    void activeCirculationPreventsDeactivation()
            throws Exception {

        String message =
                "Cannot deactivate a book title with active loans " +
                        "or reservations.";

        doThrow(new InvalidBookTitleException(message))
                .when(bookTitleService)
                .deactivate(42L);

        mockMvc.perform(
                        post(DEACTIVATE_ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(message));

        verify(bookTitleService).deactivate(42L);
    }

    @Test
    void malformedDeactivationIdentifierReturnsBadRequest()
            throws Exception {

        mockMvc.perform(
                        post("/api/v1/book-titles/invalid/deactivate")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookTitleService);
    }

    // Permanent deletion

    @Test
    void librarianCanDeleteBookTitle()
            throws Exception {

        mockMvc.perform(
                        delete(DELETE_ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                )
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(bookTitleService).delete(42L);
    }

    @Test
    void administratorCanDeleteBookTitle()
            throws Exception {

        mockMvc.perform(
                        delete(DELETE_ENDPOINT)
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                                .with(csrf())
                )
                .andExpect(status().isNoContent());

        verify(bookTitleService).delete(42L);
    }

    @Test
    void anonymousVisitorCannotDeleteBookTitle()
            throws Exception {

        mockMvc.perform(
                        delete(DELETE_ENDPOINT)
                                .with(csrf())
                )
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login"));

        verifyNoInteractions(bookTitleService);
    }

    @Test
    void memberCannotDeleteBookTitle()
            throws Exception {

        mockMvc.perform(
                        delete(DELETE_ENDPOINT)
                                .with(user("member@library.test")
                                        .roles("MEMBER"))
                                .with(csrf())
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookTitleService);
    }

    @Test
    void deletionWithoutCsrfIsForbidden()
            throws Exception {

        mockMvc.perform(
                        delete(DELETE_ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(bookTitleService);
    }

    @Test
    void missingBookTitleCannotBeDeleted()
            throws Exception {

        doThrow(new BookTitleNotFoundException(999L))
                .when(bookTitleService)
                .delete(999L);

        mockMvc.perform(
                        delete("/api/v1/book-titles/999")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                )
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.title")
                        .value("Book title not found"))
                .andExpect(jsonPath("$.detail")
                        .value("Book title not found: 999"));

        verify(bookTitleService).delete(999L);
    }

    @Test
    void physicalCopiesPreventPermanentDeletion()
            throws Exception {

        String message =
                "Cannot delete a book title with physical copies. " +
                        "Deactivate the title instead.";

        doThrow(new InvalidBookTitleException(message))
                .when(bookTitleService)
                .delete(42L);

        mockMvc.perform(
                        delete(DELETE_ENDPOINT)
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                )
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(message));

        verify(bookTitleService).delete(42L);
    }

    @Test
    void reservationHistoryPreventsPermanentDeletion()
            throws Exception {

        String message =
                "Cannot delete a book title with reservation history. " +
                        "Deactivate the title instead.";

        doThrow(new InvalidBookTitleException(message))
                .when(bookTitleService)
                .delete(42L);

        mockMvc.perform(
                        delete(DELETE_ENDPOINT)
                                .with(user("admin@library.test")
                                        .roles("ADMIN"))
                                .with(csrf())
                )
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value(message));

        verify(bookTitleService).delete(42L);
    }

    @Test
    void malformedDeletionIdentifierReturnsBadRequest()
            throws Exception {

        mockMvc.perform(
                        delete("/api/v1/book-titles/invalid")
                                .with(user("librarian@library.test")
                                        .roles("LIBRARIAN"))
                                .with(csrf())
                )
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(
                        MediaType.APPLICATION_PROBLEM_JSON
                ))
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(bookTitleService);
    }
}
