package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.config.TimeConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LibraryCalendarTests {

    @ParameterizedTest
    @CsvSource({
            "2027-01-15T22:59:59Z, 2027-01-15",
            "2027-01-15T23:00:00Z, 2027-01-16",
            "2027-06-15T21:59:59Z, 2027-06-15",
            "2027-06-15T22:00:00Z, 2027-06-16"
    })
    void shouldDetermineLibraryDateAtMidnight(
            String instant,
            String expectedDate
    ) {
        Clock clock = fixedClock(instant);

        assertEquals(
                LocalDate.parse(expectedDate),
                LocalDate.now(clock)
        );
    }

    @ParameterizedTest
    @CsvSource({
            "2027-01-15T12:00:00Z, +01:00",
            "2027-06-15T12:00:00Z, +02:00"
    })
    void shouldUseCorrectSeasonalOffset(
            String instant,
            String expectedOffset
    ) {
        Clock clock = fixedClock(instant);

        assertEquals(
                ZoneOffset.of(expectedOffset),
                ZonedDateTime.now(clock).getOffset()
        );
    }

    @ParameterizedTest
    @CsvSource({
            "2027-03-28T00:59:59Z, 2027-03-28T01:59:59, +01:00",
            "2027-03-28T01:00:00Z, 2027-03-28T03:00:00, +02:00"
    })
    void shouldHandleSpringDaylightSavingTransition(
            String instant,
            String expectedLocalTime,
            String expectedOffset
    ) {
        ZonedDateTime localTime =
                ZonedDateTime.now(fixedClock(instant));

        assertEquals(
                LocalDateTime.parse(expectedLocalTime),
                localTime.toLocalDateTime()
        );

        assertEquals(
                ZoneOffset.of(expectedOffset),
                localTime.getOffset()
        );
    }

    @ParameterizedTest
    @CsvSource({
            "2027-10-31T00:59:59Z, 2027-10-31T02:59:59, +02:00",
            "2027-10-31T01:00:00Z, 2027-10-31T02:00:00, +01:00"
    })
    void shouldHandleAutumnDaylightSavingTransition(
            String instant,
            String expectedLocalTime,
            String expectedOffset
    ) {
        ZonedDateTime localTime =
                ZonedDateTime.now(fixedClock(instant));

        assertEquals(
                LocalDateTime.parse(expectedLocalTime),
                localTime.toLocalDateTime()
        );

        assertEquals(
                ZoneOffset.of(expectedOffset),
                localTime.getOffset()
        );
    }

    @Test
    void shouldDistinguishRepeatedAutumnLocalTimes() {
        ZonedDateTime first = ZonedDateTime.now(
                fixedClock("2027-10-31T00:30:00Z")
        );

        ZonedDateTime second = ZonedDateTime.now(
                fixedClock("2027-10-31T01:30:00Z")
        );

        assertEquals(
                first.toLocalDateTime(),
                second.toLocalDateTime()
        );

        assertTrue(
                first.toInstant().isBefore(second.toInstant())
        );

        assertEquals(
                Duration.ofHours(1),
                Duration.between(
                        first.toInstant(),
                        second.toInstant()
                )
        );
    }

    @ParameterizedTest
    @CsvSource({
            "2027-01-15T23:30:00Z, 2027-01-16",
            "2027-06-15T22:30:00Z, 2027-06-16"
    })
    void shouldDeriveAuditTimestampAndBusinessDateFromSameInstant(
            String instant,
            String expectedDate
    ) {
        Clock clock = fixedClock(instant);

        Instant now = clock.instant();

        OffsetDateTime auditTimestamp =
                now.atOffset(ZoneOffset.UTC);

        LocalDate businessDate =
                now.atZone(clock.getZone()).toLocalDate();

        assertEquals(
                Instant.parse(instant),
                auditTimestamp.toInstant()
        );

        assertEquals(
                ZoneOffset.UTC,
                auditTimestamp.getOffset()
        );

        assertEquals(
                LocalDate.parse(expectedDate),
                businessDate
        );
    }

    @ParameterizedTest
    @CsvSource({
            "2027-01-25, 21, 2027-02-15",
            "2027-12-20, 21, 2028-01-10",
            "2028-02-15, 21, 2028-03-07",
            "2027-03-20, 21, 2027-04-10",
            "2027-10-20, 21, 2027-11-10",
            "2027-12-25, 14, 2028-01-08"
    })
    void shouldCalculateCalendarBasedDateExtensions(
            String startingDate,
            int days,
            String expectedDate
    ) {
        LocalDate start = LocalDate.parse(startingDate);

        assertEquals(
                LocalDate.parse(expectedDate),
                start.plusDays(days)
        );
    }

    @ParameterizedTest
    @CsvSource({
            "2027-03-27, 2027-03-29, 47",
            "2027-10-30, 2027-11-01, 49"
    })
    void shouldDistinguishCalendarDaysFromElapsedHours(
            String startingDate,
            String endingDate,
            long expectedHours
    ) {
        LocalDate start = LocalDate.parse(startingDate);
        LocalDate end = LocalDate.parse(endingDate);

        ZonedDateTime startOfFirstDay =
                start.atStartOfDay(TimeConfig.LIBRARY_ZONE);

        ZonedDateTime startOfLastDay =
                end.atStartOfDay(TimeConfig.LIBRARY_ZONE);

        assertEquals(
                2L,
                ChronoUnit.DAYS.between(start, end)
        );

        assertEquals(
                expectedHours,
                Duration.between(
                        startOfFirstDay,
                        startOfLastDay
                ).toHours()
        );
    }

    private Clock fixedClock(String instant) {
        return Clock.fixed(
                Instant.parse(instant),
                TimeConfig.LIBRARY_ZONE
        );
    }
}