package hr.algebra.librarylendingsystem;

import hr.algebra.librarylendingsystem.config.TimeConfig;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

class TimeConfigTests {

    @Test
    void shouldUseEuropeZagrebAsLibraryTimeZone() {
        assertEquals(
                ZoneId.of("Europe/Zagreb"),
                TimeConfig.LIBRARY_ZONE
        );
    }

    @Test
    void shouldCreateClockWithLibraryTimeZone() {
        Clock clock = new TimeConfig().libraryClock();

        assertEquals(
                ZoneId.of("Europe/Zagreb"),
                clock.getZone()
        );
    }

    @Test
    void shouldExposeExactlyOneClockBean() {
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(
                             TimeConfig.class
                     )) {

            assertEquals(
                    1,
                    context.getBeansOfType(Clock.class).size()
            );

            assertEquals(
                    ZoneId.of("Europe/Zagreb"),
                    context.getBean(Clock.class).getZone()
            );
        }
    }

    @Test
    void shouldExposeSingletonClockBean() {
        try (AnnotationConfigApplicationContext context =
                     new AnnotationConfigApplicationContext(
                             TimeConfig.class
                     )) {

            Clock first = context.getBean(Clock.class);
            Clock second = context.getBean(Clock.class);

            assertSame(first, second);
        }
    }

    @Test
    void shouldUseCurrentSystemTime() {
        Clock clock = new TimeConfig().libraryClock();

        Instant before = Instant.now();
        Instant actual = clock.instant();
        Instant after = Instant.now();

        assertFalse(actual.isBefore(before));
        assertFalse(actual.isAfter(after));
    }
}