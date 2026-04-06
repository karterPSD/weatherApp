package org.generations.weatherapp.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Centralized configuration object populated from {@code application.properties}.
 *
 * <p>Instead of hard-coding URLs and file paths inside classes, Spring Boot can
 * bind external configuration values into a typed Java object. This makes the
 * project easier to understand, safer to change, and simpler to configure for
 * different environments.</p>
 *
 * <p>This class uses Java {@code record} types. A record is a compact way to
 * define immutable data holders in modern Java. It is a good fit for
 * configuration because these values are read once and should not be mutated
 * during normal application execution.</p>
 */
@ConfigurationProperties(prefix = "app")
public record AppProperties(OpenMeteoProperties openMeteo, StorageProperties storage) {

    /**
     * Groups configuration values related to the external Open-Meteo service.
     *
     * @param geocodingBaseUrl base URL used to turn a city name into coordinates
     * @param forecastBaseUrl base URL used to request current weather and daily forecast data
     */
    public record OpenMeteoProperties(String geocodingBaseUrl, String forecastBaseUrl) {
    }

    /**
     * Groups configuration values related to local file persistence.
     *
     * @param filePath file path where successful searches are stored as JSON
     */
    public record StorageProperties(String filePath) {
    }
}
