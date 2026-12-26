package hr.algebra.librarylendingsystem.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration(proxyBeanMethods = false)
public class TimeConfig {

    public static final ZoneId LIBRARY_ZONE =
            ZoneId.of("Europe/Zagreb");

    @Bean
    public Clock libraryClock() {
        return Clock.system(LIBRARY_ZONE);
    }
}