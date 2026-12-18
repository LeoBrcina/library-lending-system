package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.domain.AppUser;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestion;
import hr.algebra.librarylendingsystem.domain.PurchaseSuggestionStatus;
import hr.algebra.librarylendingsystem.domain.Role;
import hr.algebra.librarylendingsystem.repository.AppUserRepository;
import hr.algebra.librarylendingsystem.repository.PurchaseSuggestionRepository;
import hr.algebra.librarylendingsystem.repository.RoleRepository;
import hr.algebra.librarylendingsystem.service.PurchaseSuggestionService;
import hr.algebra.librarylendingsystem.service.dto.PurchaseSuggestionReviewCommand;
import hr.algebra.librarylendingsystem.service.exception.PurchaseSuggestionReviewConflictException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class PurchaseSuggestionReviewConcurrencyTests {

    @Autowired
    private PurchaseSuggestionService service;

    @Autowired
    private PurchaseSuggestionRepository suggestionRepository;

    @Autowired
    private AppUserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    private final List<Long> createdUserIds = new ArrayList<>();
    private Long suggestionId;
    private AppUser firstReviewer;
    private AppUser secondReviewer;

    @BeforeEach
    void setUp() {
        AppUser member = createUser("MEMBER");
        firstReviewer = createUser("LIBRARIAN");
        secondReviewer = createUser("LIBRARIAN");

        PurchaseSuggestion suggestion =
                suggestionRepository.saveAndFlush(
                        new PurchaseSuggestion(
                                member,
                                "Concurrency Test Book",
                                "Test simultaneous acquisition reviews."
                        )
                );

        suggestionId = suggestion.getId();
    }

    @AfterEach
    void tearDown() {
        if (suggestionId != null) {
            suggestionRepository.deleteById(suggestionId);
        }

        for (Long userId : createdUserIds) {
            userRepository.deleteById(userId);
        }

        SecurityContextHolder.clearContext();
    }

    @Test
    void onlyOneConcurrentReviewCanSucceed() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        try {
            Future<ReviewAttempt> first = executor.submit(
                    () -> attemptReview(
                            firstReviewer.getEmail(),
                            PurchaseSuggestionStatus.APPROVED,
                            "First reviewer.",
                            ready,
                            start
                    )
            );

            Future<ReviewAttempt> second = executor.submit(
                    () -> attemptReview(
                            secondReviewer.getEmail(),
                            PurchaseSuggestionStatus.REJECTED,
                            "Second reviewer.",
                            ready,
                            start
                    )
            );

            assertTrue(
                    ready.await(10, TimeUnit.SECONDS),
                    "Both reviewer threads must be ready."
            );

            start.countDown();

            ReviewAttempt firstResult =
                    first.get(20, TimeUnit.SECONDS);

            ReviewAttempt secondResult =
                    second.get(20, TimeUnit.SECONDS);

            long successes = List.of(firstResult, secondResult)
                    .stream()
                    .filter(ReviewAttempt::succeeded)
                    .count();

            assertEquals(
                    1,
                    successes,
                    "Exactly one review must succeed."
            );

            ReviewAttempt winner = firstResult.succeeded()
                    ? firstResult
                    : secondResult;

            PurchaseSuggestion persisted =
                    suggestionRepository
                            .findForReviewById(suggestionId)
                            .orElseThrow();

            assertEquals(
                    winner.decision(),
                    persisted.getStatus()
            );

            assertEquals(
                    winner.reviewerEmail(),
                    persisted.getReviewedBy().getEmail()
            );

            assertEquals(
                    winner.notes(),
                    persisted.getReviewNotes()
            );

            assertNotNull(persisted.getReviewedAt());
        } finally {
            start.countDown();
            executor.shutdownNow();
        }
    }

    private ReviewAttempt attemptReview(
            String reviewerEmail,
            PurchaseSuggestionStatus decision,
            String notes,
            CountDownLatch ready,
            CountDownLatch start
    ) throws InterruptedException {

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        reviewerEmail,
                        "unused",
                        List.of(
                                new SimpleGrantedAuthority(
                                        "ROLE_LIBRARIAN"
                                )
                        )
                )
        );

        SecurityContextHolder.setContext(context);

        try {
            ready.countDown();

            if (!start.await(10, TimeUnit.SECONDS)) {
                throw new IllegalStateException(
                        "Concurrent review did not start."
                );
            }

            try {
                service.review(
                        suggestionId,
                        new PurchaseSuggestionReviewCommand(
                                decision,
                                notes
                        )
                );

                return new ReviewAttempt(
                        reviewerEmail,
                        decision,
                        notes,
                        true
                );
            } catch (PurchaseSuggestionReviewConflictException exception) {
                return new ReviewAttempt(
                        reviewerEmail,
                        decision,
                        notes,
                        false
                );
            }
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private AppUser createUser(String roleName) {
        Role role = roleRepository.findByName(roleName)
                .orElseThrow();

        AppUser user = new AppUser(
                "review-" + UUID.randomUUID() + "@library.test",
                "test-password-hash",
                "Concurrent",
                "Reviewer"
        );

        user.addRole(role);

        AppUser saved = userRepository.saveAndFlush(user);

        createdUserIds.add(saved.getId());

        return saved;
    }

    private record ReviewAttempt(
            String reviewerEmail,
            PurchaseSuggestionStatus decision,
            String notes,
            boolean succeeded
    ) {
    }
}
