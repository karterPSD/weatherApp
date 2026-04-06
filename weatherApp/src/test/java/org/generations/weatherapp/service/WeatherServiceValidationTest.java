package org.generations.weatherapp.service;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.generations.weatherapp.client.OpenMeteoClient;
import org.generations.weatherapp.repository.WeatherHistoryRepository;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

/**
 * Unit tests covering city input validation rules.
 *
 * <p>These tests focus on invalid input scenarios because input validation is
 * one of the most important protections in this application.</p>
 */
class WeatherServiceValidationTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-04-06T08:15:30Z"), ZoneOffset.UTC);

    private final OpenMeteoClient openMeteoClient = mock(OpenMeteoClient.class);
    private final WeatherHistoryRepository weatherHistoryRepository = mock(WeatherHistoryRepository.class);
    private final WeatherService weatherService = new WeatherService(openMeteoClient, weatherHistoryRepository, FIXED_CLOCK);

    @Test
    void shouldRejectBlankCity() {
        assertThrows(IllegalArgumentException.class, () -> weatherService.getWeatherByCity("   "));
    }

    @Test
    void shouldRejectCityWithUnsupportedCharacters() {
        assertThrows(IllegalArgumentException.class, () -> weatherService.getWeatherByCity("Rome123"));
    }

    @Test
    void shouldRejectTooLongCity() {
        String city = "L".repeat(101);
        assertThrows(IllegalArgumentException.class, () -> weatherService.getWeatherByCity(city));
    }
}
