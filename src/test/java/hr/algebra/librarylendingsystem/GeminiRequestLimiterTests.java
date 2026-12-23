
package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiProperties;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiProviderException;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiProviderException.Reason;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiRequestLimiter;
import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiRequestLimiter.Permit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeminiRequestLimiterTests {

    private AtomicLong nanoTime;

    @BeforeEach
    void setUp() {

        nanoTime = new AtomicLong();
    }

    @Test
    void firstRequestIsAdmitted() {

        GeminiRequestLimiter limiter =
                createLimiter(2, 5, 50);

        assertThatCode(
                () -> admitAndRelease(limiter)
        ).doesNotThrowAnyException();
    }

    @Test
    void concurrentRequestsAreAdmittedUpToLimit() {

        GeminiRequestLimiter limiter =
                createLimiter(2, 5, 50);

        try (Permit first = limiter.acquire();
             Permit second = limiter.acquire()) {

            assertRateLimited(limiter);
        }
    }

    @Test
    void releasingPermitRestoresConcurrencyCapacity() {

        GeminiRequestLimiter limiter =
                createLimiter(1, 5, 50);

        try (Permit first = limiter.acquire()) {

            assertRateLimited(limiter);
        }

        assertThatCode(
                () -> admitAndRelease(limiter)
        ).doesNotThrowAnyException();
    }

    @Test
    void closingPermitTwiceDoesNotReleaseExtraCapacity() {

        GeminiRequestLimiter limiter =
                createLimiter(1, 5, 50);

        Permit first = limiter.acquire();

        first.close();

        try (Permit second = limiter.acquire()) {

            first.close();

            assertRateLimited(limiter);
        }
    }

    @Test
    void minuteQuotaCountsCompletedRequests() {

        GeminiRequestLimiter limiter =
                createLimiter(2, 5, 50);

        admitRequests(limiter, 5);

        assertRateLimited(limiter);
    }

    @Test
    void minuteQuotaDoesNotResetBeforeSixtySeconds() {

        GeminiRequestLimiter limiter =
                createLimiter(1, 2, 50);

        admitRequests(limiter, 2);

        advance(
                Duration.ofMinutes(1)
                        .minusNanos(1)
        );

        assertRateLimited(limiter);
    }

    @Test
    void minuteQuotaExpiresAtExactWindowBoundary() {

        GeminiRequestLimiter limiter =
                createLimiter(1, 2, 50);

        admitRequests(limiter, 2);

        advance(Duration.ofMinutes(1));

        admitRequests(limiter, 2);

        assertRateLimited(limiter);
    }

    @Test
    void minuteQuotaExpiresRequestsIndividually() {

        GeminiRequestLimiter limiter =
                createLimiter(1, 2, 50);

        admitAndRelease(limiter);

        advance(Duration.ofSeconds(30));

        admitAndRelease(limiter);

        assertRateLimited(limiter);

        advance(Duration.ofSeconds(30));

        admitAndRelease(limiter);

        assertRateLimited(limiter);

        advance(Duration.ofSeconds(30));

        admitAndRelease(limiter);
    }

    @Test
    void dailyQuotaRemainsEnforcedAcrossMinuteWindows() {

        GeminiRequestLimiter limiter =
                createLimiter(1, 2, 3);

        admitRequests(limiter, 2);

        advance(Duration.ofMinutes(1));

        admitAndRelease(limiter);

        advance(Duration.ofMinutes(1));

        assertRateLimited(limiter);
    }

    @Test
    void dailyQuotaDoesNotResetBeforeTwentyFourHours() {

        GeminiRequestLimiter limiter =
                createLimiter(1, 1, 1);

        admitAndRelease(limiter);

        advance(
                Duration.ofHours(24)
                        .minusNanos(1)
        );

        assertRateLimited(limiter);
    }

    @Test
    void dailyQuotaExpiresAtExactWindowBoundary() {

        GeminiRequestLimiter limiter =
                createLimiter(1, 1, 1);

        admitAndRelease(limiter);

        advance(Duration.ofHours(24));

        admitAndRelease(limiter);

        assertRateLimited(limiter);
    }

    @Test
    void dailyQuotaExpiresRequestsIndividually() {

        GeminiRequestLimiter limiter =
                createLimiter(1, 2, 2);

        admitAndRelease(limiter);

        advance(Duration.ofHours(12));

        admitAndRelease(limiter);

        assertRateLimited(limiter);

        advance(Duration.ofHours(12));

        admitAndRelease(limiter);

        assertRateLimited(limiter);

        advance(Duration.ofHours(12));

        admitAndRelease(limiter);
    }

    @Test
    void rejectedConcurrencyAttemptsDoNotConsumeQuota() {

        GeminiRequestLimiter limiter =
                createLimiter(1, 2, 2);

        try (Permit first = limiter.acquire()) {

            for (int i = 0; i < 10; i++) {

                assertRateLimited(limiter);
            }
        }

        admitAndRelease(limiter);

        assertRateLimited(limiter);
    }

    @Test
    void rejectedMinuteAttemptsDoNotConsumeDailyQuota() {

        GeminiRequestLimiter limiter =
                createLimiter(1, 1, 2);

        admitAndRelease(limiter);

        for (int i = 0; i < 10; i++) {

            assertRateLimited(limiter);
        }

        advance(Duration.ofMinutes(1));

        admitAndRelease(limiter);

        advance(Duration.ofMinutes(1));

        assertRateLimited(limiter);
    }

    @Test
    void rejectedDailyAttemptsDoNotExtendQuotaWindow() {

        GeminiRequestLimiter limiter =
                createLimiter(1, 1, 1);

        admitAndRelease(limiter);

        advance(Duration.ofHours(23));

        for (int i = 0; i < 10; i++) {

            assertRateLimited(limiter);
        }

        advance(Duration.ofHours(1));

        admitAndRelease(limiter);
    }

    @Test
    void activeRequestRemainsActiveAfterMinuteWindowExpires() {

        GeminiRequestLimiter limiter =
                createLimiter(1, 1, 50);

        try (Permit first = limiter.acquire()) {

            advance(Duration.ofMinutes(1));

            assertRateLimited(limiter);
        }

        admitAndRelease(limiter);
    }

    @Test
    void activeRequestRemainsActiveAfterDailyWindowExpires() {

        GeminiRequestLimiter limiter =
                createLimiter(1, 1, 1);

        try (Permit first = limiter.acquire()) {

            advance(Duration.ofHours(24));

            assertRateLimited(limiter);
        }

        admitAndRelease(limiter);
    }

    @Test
    void failedExecutionReleasesPermitButDoesNotRefundQuota() {

        GeminiRequestLimiter limiter =
                createLimiter(1, 2, 2);

        assertThatThrownBy(() -> {

            try (Permit permit = limiter.acquire()) {

                throw new IllegalStateException(
                        "Simulated execution failure"
                );
            }
        }).isInstanceOf(IllegalStateException.class);

        admitAndRelease(limiter);

        assertRateLimited(limiter);
    }

    @Test
    void expiredRequestsAreRemovedAfterLongInactivity() {

        GeminiRequestLimiter limiter =
                createLimiter(1, 2, 3);

        admitRequests(limiter, 2);

        advance(Duration.ofMinutes(1));

        admitAndRelease(limiter);

        advance(Duration.ofDays(7));

        admitRequests(limiter, 2);

        advance(Duration.ofMinutes(1));

        admitAndRelease(limiter);

        assertRateLimited(limiter);
    }

    @Test
    void independentLimiterInstancesHaveIndependentQuotas() {

        GeminiRequestLimiter first =
                createLimiter(1, 1, 1);

        GeminiRequestLimiter second =
                createLimiter(1, 1, 1);

        admitAndRelease(first);

        assertRateLimited(first);

        admitAndRelease(second);

        assertRateLimited(second);
    }

    @Test
    void concurrentAdmissionDoesNotExceedConcurrencyLimit()
            throws Exception {

        GeminiRequestLimiter limiter =
                createLimiter(2, 15, 50);

        List<Permit> permits =
                raceForPermits(limiter, 12);

        try {

            assertThat(permits).hasSize(2);

            assertRateLimited(limiter);

        } finally {

            permits.forEach(Permit::close);
        }

        admitAndRelease(limiter);
    }

    @Test
    void concurrentAdmissionDoesNotOversubscribeMinuteQuota()
            throws Exception {

        GeminiRequestLimiter limiter =
                createLimiter(5, 5, 50);

        admitRequests(limiter, 3);

        List<Permit> permits =
                raceForPermits(limiter, 12);

        try {

            assertThat(permits).hasSize(2);

        } finally {

            permits.forEach(Permit::close);
        }

        assertRateLimited(limiter);
    }

    @Test
    void concurrentAdmissionDoesNotOversubscribeDailyQuota()
            throws Exception {

        GeminiRequestLimiter limiter =
                createLimiter(5, 5, 6);

        admitRequests(limiter, 5);

        advance(Duration.ofMinutes(1));

        List<Permit> permits =
                raceForPermits(limiter, 12);

        try {

            assertThat(permits).hasSize(1);

        } finally {

            permits.forEach(Permit::close);
        }

        advance(Duration.ofMinutes(1));

        assertRateLimited(limiter);
    }

    private List<Permit> raceForPermits(
            GeminiRequestLimiter limiter,
            int numberOfThreads
    ) throws Exception {

        ExecutorService executor =
                Executors.newFixedThreadPool(
                        numberOfThreads
                );

        CountDownLatch ready =
                new CountDownLatch(numberOfThreads);

        CountDownLatch start =
                new CountDownLatch(1);

        List<Future<Permit>> futures =
                new ArrayList<>();

        List<Permit> admitted =
                new ArrayList<>();

        try {

            for (int i = 0; i < numberOfThreads; i++) {

                futures.add(
                        executor.submit(() -> {

                            ready.countDown();

                            if (!start.await(
                                    5,
                                    TimeUnit.SECONDS
                            )) {

                                throw new IllegalStateException(
                                        "Admission race did not start."
                                );
                            }

                            try {

                                return limiter.acquire();

                            } catch (GeminiProviderException exception) {

                                assertThat(exception.getReason())
                                        .isEqualTo(
                                                Reason.RATE_LIMITED
                                        );

                                return null;
                            }
                        })
                );
            }

            assertThat(
                    ready.await(5, TimeUnit.SECONDS)
            ).isTrue();

            start.countDown();

            for (Future<Permit> future : futures) {

                Permit permit =
                        future.get(5, TimeUnit.SECONDS);

                if (permit != null) {

                    admitted.add(permit);
                }
            }

            return admitted;

        } catch (Exception | AssertionError failure) {

            admitted.forEach(Permit::close);

            throw failure;

        } finally {

            start.countDown();

            executor.shutdownNow();
        }
    }

    private GeminiRequestLimiter createLimiter(
            int concurrent,
            int perMinute,
            int perDay
    ) {

        GeminiProperties properties =
                new GeminiProperties(
                        "synthetic-test-key",
                        "gemini-3.5-flash-lite",
                        Duration.ofSeconds(5),
                        Duration.ofSeconds(30),
                        2048,
                        concurrent,
                        perMinute,
                        perDay
                );

        return new GeminiRequestLimiter(
                properties,
                nanoTime::get
        );
    }

    private void admitRequests(
            GeminiRequestLimiter limiter,
            int count
    ) {

        for (int i = 0; i < count; i++) {

            admitAndRelease(limiter);
        }
    }

    private void admitAndRelease(
            GeminiRequestLimiter limiter
    ) {

        try (Permit permit = limiter.acquire()) {

            // Simulate a completed request.
        }
    }

    private void advance(Duration duration) {

        nanoTime.addAndGet(
                duration.toNanos()
        );
    }

    private void assertRateLimited(
            GeminiRequestLimiter limiter
    ) {

        assertThatThrownBy(() -> {

            try (Permit permit = limiter.acquire()) {

                // Unexpected admission.
            }
        })
                .isInstanceOfSatisfying(
                        GeminiProviderException.class,
                        exception ->
                                assertThat(
                                        exception.getReason()
                                ).isEqualTo(
                                        Reason.RATE_LIMITED
                                )
                );
    }
}
