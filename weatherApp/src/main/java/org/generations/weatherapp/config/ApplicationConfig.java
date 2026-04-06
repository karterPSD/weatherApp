package org.generations.weatherapp.config;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Spring configuration class for shared infrastructure objects.
 *
 * <p>In Spring, a configuration class is responsible for describing objects
 * that should be created once and reused across the application. These objects
 * are usually technical dependencies, not business logic.</p>
 *
 * <p>This project keeps such setup in one place so new developers can quickly
 * see which reusable components are created by the framework.</p>
 */
@Configuration
@EnableConfigurationProperties(AppProperties.class)
public class ApplicationConfig {

    /**
     * Creates the shared {@link HttpClient} bean used for external API calls.
     *
     * <p>A bean is an object managed by Spring. By exposing the HTTP client as a
     * bean, the same configured instance can be injected wherever it is needed,
     * instead of creating a new client for every request.</p>
     *
     * <p>The connect timeout limits how long the application waits while trying
     * to establish a network connection to the provider.</p>
     *
     * @return reusable HTTP client configured for this project
     */
    @Bean
    public HttpClient httpClient() {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    /**
     * Creates the shared clock used whenever the application needs the current time.
     *
     * <p>Injecting a {@link Clock} instead of calling {@code now()} directly
     * makes time-dependent code easier to test because unit tests can provide a
     * fixed clock.</p>
     *
     * @return system clock configured with the default JVM time zone
     */
    @Bean
    public Clock clock() {
        return Clock.systemDefaultZone();
    }
}
