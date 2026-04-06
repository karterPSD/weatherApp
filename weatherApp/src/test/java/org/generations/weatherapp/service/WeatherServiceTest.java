package org.generations.weatherapp.service;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.List;
import org.generations.weatherapp.client.OpenMeteoClient;
import org.generations.weatherapp.dto.OpenMeteoGeocodingResponse;
import org.generations.weatherapp.dto.OpenMeteoWeatherResponse;
import org.generations.weatherapp.exception.CityNotFoundException;
import org.generations.weatherapp.exception.ExternalServiceException;
import org.generations.weatherapp.model.WeatherResponse;
import org.generations.weatherapp.repository.WeatherHistoryRepository;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit tests covering the main success and failure paths of {@link WeatherService}.
 *
 * <p>These tests mock both the external client and the repository so the
 * service can be verified as a pure orchestration component.</p>
 */
class WeatherServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-04-06T08:15:30Z"), ZoneOffset.UTC);

    private final OpenMeteoClient openMeteoClient = mock(OpenMeteoClient.class);
    private final WeatherHistoryRepository weatherHistoryRepository = mock(WeatherHistoryRepository.class);
    private final WeatherService weatherService = new WeatherService(openMeteoClient, weatherHistoryRepository, FIXED_CLOCK);

    @Test
    void shouldReturnWeatherAndPersistHistoryForValidCity() {
        when(openMeteoClient.searchCity("Rome")).thenReturn(new OpenMeteoGeocodingResponse(List.of(
                new OpenMeteoGeocodingResponse.GeocodingResult("Rome", "Italy", 41.9028, 12.4964)
        )));
        when(openMeteoClient.fetchWeather(41.9028, 12.4964)).thenReturn(buildWeatherResponsePayload(20.0, 1));

        WeatherResponse response = weatherService.getWeatherByCity("  Rome  ");

        assertEquals("Rome", response.cityQuery());
        assertEquals("Rome", response.location().city());
        assertEquals("Italy", response.location().country());
        assertEquals(41.9028, response.location().coordinates().latitude(), 0.0001);
        assertEquals(12.4964, response.location().coordinates().longitude(), 0.0001);
        assertEquals(20.0, response.temperature().celsius(), 0.001);
        assertEquals(68.0, response.temperature().fahrenheit(), 0.001);
        assertEquals(19.5, response.details().apparentTemperatureCelsius(), 0.001);
        assertEquals(60.0, response.details().relativeHumidity(), 0.001);
        assertEquals(14.7, response.details().windSpeedKmh(), 0.001);
        assertEquals(1, response.details().weatherCode());
        assertEquals("Mainly clear", response.details().weatherDescription());
        assertEquals(7, response.weeklyForecast().size());
        assertEquals("2026-04-06", response.weeklyForecast().get(0).date());
        assertEquals(13.0, response.weeklyForecast().get(0).temperature().minCelsius(), 0.001);
        assertEquals(75.2, response.weeklyForecast().get(1).temperature().maxFahrenheit(), 0.001);
        assertEquals("Overcast", response.weeklyForecast().get(1).weatherDescription());
        assertEquals("Open-Meteo", response.source());
        assertEquals("2026-04-06T08:15:30Z", response.retrievedAt().toString());

        ArgumentCaptor<WeatherResponse> savedResponse = ArgumentCaptor.forClass(WeatherResponse.class);
        verify(weatherHistoryRepository).save(savedResponse.capture());
        assertEquals(response, savedResponse.getValue());
        verify(openMeteoClient).searchCity("Rome");
        verify(openMeteoClient).fetchWeather(41.9028, 12.4964);
    }

    @Test
    void shouldReturnCachedResponseWhenCityWasSearchedWithinLastHour() {
        when(openMeteoClient.searchCity("Rome")).thenReturn(new OpenMeteoGeocodingResponse(List.of(
                new OpenMeteoGeocodingResponse.GeocodingResult("Rome", "Italy", 41.9028, 12.4964)
        )));
        when(openMeteoClient.fetchWeather(41.9028, 12.4964)).thenReturn(buildWeatherResponsePayload(20.0, 1));

        WeatherResponse firstResponse = weatherService.getWeatherByCity("Rome");
        WeatherResponse cachedResponse = weatherService.getWeatherByCity(" Rome ");

        assertEquals(firstResponse, cachedResponse);
        verify(openMeteoClient).searchCity("Rome");
        verify(openMeteoClient).fetchWeather(41.9028, 12.4964);
        verify(weatherHistoryRepository).save(firstResponse);
    }

    @Test
    void shouldRefreshCacheWhenEntryIsOlderThanOneHour() {
        MutableClock mutableClock = new MutableClock(Instant.parse("2026-04-06T08:15:30Z"), ZoneOffset.UTC);
        WeatherService expiringCacheService = new WeatherService(openMeteoClient, weatherHistoryRepository, mutableClock);

        when(openMeteoClient.searchCity("Rome"))
                .thenReturn(new OpenMeteoGeocodingResponse(List.of(
                        new OpenMeteoGeocodingResponse.GeocodingResult("Rome", "Italy", 41.9028, 12.4964)
                )))
                .thenReturn(new OpenMeteoGeocodingResponse(List.of(
                        new OpenMeteoGeocodingResponse.GeocodingResult("Rome", "Italy", 41.9028, 12.4964)
                )));
        when(openMeteoClient.fetchWeather(41.9028, 12.4964))
                .thenReturn(buildWeatherResponsePayload(20.0, 1))
                .thenReturn(buildWeatherResponsePayload(21.0, 2));

        WeatherResponse firstResponse = expiringCacheService.getWeatherByCity("Rome");
        mutableClock.setInstant(Instant.parse("2026-04-06T09:16:00Z"));
        WeatherResponse refreshedResponse = expiringCacheService.getWeatherByCity("Rome");

        assertEquals(20.0, firstResponse.temperature().celsius(), 0.001);
        assertEquals(21.0, refreshedResponse.temperature().celsius(), 0.001);
        verify(openMeteoClient, times(2)).searchCity("Rome");
        verify(openMeteoClient, times(2)).fetchWeather(41.9028, 12.4964);
    }

    @Test
    void shouldThrowWhenCityDoesNotExist() {
        when(openMeteoClient.searchCity("Atlantis")).thenReturn(new OpenMeteoGeocodingResponse(List.of()));

        CityNotFoundException exception = assertThrows(
                CityNotFoundException.class,
                () -> weatherService.getWeatherByCity("Atlantis")
        );

        assertEquals("No location was found for city: Atlantis", exception.getMessage());
        verify(openMeteoClient).searchCity("Atlantis");
        verifyNoInteractions(weatherHistoryRepository);
    }

    @Test
    void shouldFailWhenProviderReturnsIncompleteGeocodingPayload() {
        when(openMeteoClient.searchCity("Rome")).thenReturn(new OpenMeteoGeocodingResponse(List.of(
                new OpenMeteoGeocodingResponse.GeocodingResult("Rome", "Italy", null, 12.4964)
        )));

        ExternalServiceException exception = assertThrows(
                ExternalServiceException.class,
                () -> weatherService.getWeatherByCity("Rome")
        );

        assertEquals(ExternalServiceException.FailureType.INVALID_RESPONSE, exception.getFailureType());
        assertEquals("The weather service returned data in an unexpected format. Please try again later.", exception.getUserMessage());
        verify(openMeteoClient).searchCity("Rome");
        verifyNoInteractions(weatherHistoryRepository);
    }

    @Test
    void shouldFailWhenProviderReturnsIncompleteWeatherPayload() {
        when(openMeteoClient.searchCity("Rome")).thenReturn(new OpenMeteoGeocodingResponse(List.of(
                new OpenMeteoGeocodingResponse.GeocodingResult("Rome", "Italy", 41.9028, 12.4964)
        )));
        when(openMeteoClient.fetchWeather(41.9028, 12.4964)).thenReturn(new OpenMeteoWeatherResponse(
                new OpenMeteoWeatherResponse.CurrentWeatherPayload(
                        20.0,
                        60.0,
                        19.5,
                        null,
                        1,
                        null,
                        null,
                        null,
                        null,
                        null
                ),
                null,
                new OpenMeteoWeatherResponse.DailyWeatherPayload(
                        List.of("2026-04-06"),
                        List.of(22.0),
                        List.of(13.0),
                        null,
                        null,
                        List.of(1)
                ),
                null
        ));

        ExternalServiceException exception = assertThrows(
                ExternalServiceException.class,
                () -> weatherService.getWeatherByCity("Rome")
        );

        assertEquals(ExternalServiceException.FailureType.INVALID_RESPONSE, exception.getFailureType());
        assertEquals("The weather service returned data in an unexpected format. Please try again later.", exception.getUserMessage());
        verify(openMeteoClient).searchCity("Rome");
        verify(openMeteoClient).fetchWeather(41.9028, 12.4964);
        verifyNoInteractions(weatherHistoryRepository);
    }

    @Test
    void shouldFailWhenProviderReturnsIncompleteDailyForecastPayload() {
        when(openMeteoClient.searchCity("Rome")).thenReturn(new OpenMeteoGeocodingResponse(List.of(
                new OpenMeteoGeocodingResponse.GeocodingResult("Rome", "Italy", 41.9028, 12.4964)
        )));
        when(openMeteoClient.fetchWeather(41.9028, 12.4964)).thenReturn(new OpenMeteoWeatherResponse(
                new OpenMeteoWeatherResponse.CurrentWeatherPayload(
                        20.0,
                        60.0,
                        19.5,
                        null,
                        1,
                        null,
                        null,
                        14.7,
                        null,
                        null
                ),
                null,
                new OpenMeteoWeatherResponse.DailyWeatherPayload(
                        List.of("2026-04-06", "2026-04-07"),
                        List.of(22.0),
                        List.of(13.0, 15.0),
                        null,
                        null,
                        List.of(1, 3)
                ),
                null
        ));

        ExternalServiceException exception = assertThrows(
                ExternalServiceException.class,
                () -> weatherService.getWeatherByCity("Rome")
        );

        assertEquals(ExternalServiceException.FailureType.INVALID_RESPONSE, exception.getFailureType());
        assertEquals("The weather service returned data in an unexpected format. Please try again later.", exception.getUserMessage());
        verify(openMeteoClient).searchCity("Rome");
        verify(openMeteoClient).fetchWeather(41.9028, 12.4964);
        verifyNoInteractions(weatherHistoryRepository);
    }

    private OpenMeteoWeatherResponse buildWeatherResponsePayload(double temperature, int weatherCode) {
        return new OpenMeteoWeatherResponse(
                new OpenMeteoWeatherResponse.CurrentWeatherPayload(
                        temperature,
                        60.0,
                        temperature - 0.5,
                        null,
                        weatherCode,
                        null,
                        null,
                        14.7,
                        null,
                        null
                ),
                null,
                new OpenMeteoWeatherResponse.DailyWeatherPayload(
                        List.of("2026-04-06", "2026-04-07", "2026-04-08", "2026-04-09", "2026-04-10", "2026-04-11", "2026-04-12"),
                        List.of(22.0, 24.0, 23.5, 21.0, 20.0, 19.0, 18.0),
                        List.of(13.0, 15.0, 14.0, 12.5, 11.0, 10.0, 9.0),
                        null,
                        null,
                        List.of(weatherCode, 3, 2, 61, 1, 0, 45)
                ),
                null
        );
    }

    private static final class MutableClock extends Clock {

        private Instant instant;
        private final ZoneId zoneId;

        private MutableClock(Instant instant, ZoneId zoneId) {
            this.instant = instant;
            this.zoneId = zoneId;
        }

        @Override
        public ZoneId getZone() {
            return zoneId;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return new MutableClock(instant, zone);
        }

        @Override
        public Instant instant() {
            return instant;
        }

        private void setInstant(Instant instant) {
            this.instant = instant;
        }
    }
}
