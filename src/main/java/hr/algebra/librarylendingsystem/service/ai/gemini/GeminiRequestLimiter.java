package hr.algebra.librarylendingsystem.service.ai.gemini;

import hr.algebra.librarylendingsystem.service.ai.gemini.GeminiProviderException.Reason;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import java.util.function.LongSupplier;

public final class GeminiRequestLimiter {

    private static final long MINUTE_NANOS =
            Duration.ofMinutes(1).toNanos();

    private static final long DAY_NANOS =
            Duration.ofHours(24).toNanos();

    private final int maxConcurrentRequests;
    private final int maxRequestsPerMinute;
    private final int maxRequestsPerDay;

    private final LongSupplier nanoTime;

    private final Deque<Long> admittedRequests =
            new ArrayDeque<>();

    private int activeRequests;

    public GeminiRequestLimiter(
            GeminiProperties properties
    ) {

        this(
                properties,
                System::nanoTime
        );
    }

    public GeminiRequestLimiter(
            GeminiProperties properties,
            LongSupplier nanoTime
    ) {

        this.maxConcurrentRequests =
                properties.maxConcurrentRequests();

        this.maxRequestsPerMinute =
                properties.maxRequestsPerMinute();

        this.maxRequestsPerDay =
                properties.maxRequestsPerDay();

        this.nanoTime =
                Objects.requireNonNull(nanoTime);
    }

    public synchronized Permit acquire() {

        long now = nanoTime.getAsLong();

        removeExpiredRequests(now);

        if (activeRequests >= maxConcurrentRequests) {

            throw limitExceeded();
        }

        if (admittedRequests.size()
                >= maxRequestsPerDay) {

            throw limitExceeded();
        }

        if (countRequestsInLastMinute(now)
                >= maxRequestsPerMinute) {

            throw limitExceeded();
        }

        admittedRequests.addLast(now);

        activeRequests++;

        return new Permit(this);
    }

    private void removeExpiredRequests(long now) {

        while (!admittedRequests.isEmpty()
                && now - admittedRequests.getFirst()
                >= DAY_NANOS) {

            admittedRequests.removeFirst();
        }
    }

    private int countRequestsInLastMinute(long now) {

        int count = 0;

        for (Long timestamp : admittedRequests) {

            if (now - timestamp < MINUTE_NANOS) {

                count++;
            }
        }

        return count;
    }

    private synchronized void release(Permit permit) {

        if (permit.closed) {

            return;
        }

        permit.closed = true;

        activeRequests--;
    }

    private GeminiProviderException limitExceeded() {

        return new GeminiProviderException(
                Reason.RATE_LIMITED
        );
    }

    public static final class Permit
            implements AutoCloseable {

        private final GeminiRequestLimiter owner;

        private boolean closed;

        private Permit(GeminiRequestLimiter owner) {

            this.owner = owner;
        }

        @Override
        public void close() {

            owner.release(this);
        }
    }
}