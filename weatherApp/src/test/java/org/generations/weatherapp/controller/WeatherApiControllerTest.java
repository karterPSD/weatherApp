package org.generations.weatherapp.controller;

import java.time.OffsetDateTime;
import java.util.List;
import org.generations.weatherapp.exception.CityNotFoundException;
import org.generations.weatherapp.exception.ExternalServiceException;
import org.generations.weatherapp.model.Coordinates;
import org.generations.weatherapp.model.DailyForecast;
import org.generations.weatherapp.model.DailyTemperature;
import org.generations.weatherapp.model.Location;
import org.generations.weatherapp.model.Temperature;
import org.generations.weatherapp.model.WeatherDetails;
import org.generations.weatherapp.model.WeatherResponse;
import org.generations.weatherapp.service.WeatherService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Web-layer tests for {@link WeatherApiController}.
 *
 * <p>{@link WebMvcTest} starts only the MVC components needed to test request
 * handling. The real service is replaced with a mock so these tests can focus
 * on HTTP status codes, JSON payloads, and error mapping.</p>
 */
@WebMvcTest(WeatherApiController.class)
@Import(GlobalExceptionHandler.class)
class WeatherApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private WeatherService weatherService;

    @Test
    void shouldReturnWeatherPayloadForValidCity() throws Exception {
        when(weatherService.getWeatherByCity("Rome")).thenReturn(new WeatherResponse(
                "Rome",
                new Location("Rome", "Italy", new Coordinates(41.9028, 12.4964)),
                new Temperature(20.0, 68.0),
                new WeatherDetails(19.5, 60.0, 14.7, 1, "Mainly clear"),
                List.of(
                        new DailyForecast("2026-04-06", new DailyTemperature(13.0, 22.0, 55.4, 71.6), 1, "Mainly clear")
                ),
                "Open-Meteo",
                OffsetDateTime.parse("2026-04-06T10:15:30+02:00")
        ));

        mockMvc.perform(get("/api/weather").param("city", "Rome"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cityQuery").value("Rome"))
                .andExpect(jsonPath("$.location.city").value("Rome"))
                .andExpect(jsonPath("$.temperature.celsius").value(20.0))
                .andExpect(jsonPath("$.details.weatherDescription").value("Mainly clear"))
                .andExpect(jsonPath("$.weeklyForecast[0].date").value("2026-04-06"))
                .andExpect(jsonPath("$.weeklyForecast[0].temperature.maxCelsius").value(22.0));
    }

    @Test
    void shouldReturnNotFoundWhenCityDoesNotExist() throws Exception {
        when(weatherService.getWeatherByCity("Atlantis"))
                .thenThrow(new CityNotFoundException("No location was found for city: Atlantis"));

        mockMvc.perform(get("/api/weather").param("city", "Atlantis"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("No location was found for city: Atlantis"));
    }

    @Test
    void shouldReturnGatewayTimeoutWhenProviderTimesOut() throws Exception {
        when(weatherService.getWeatherByCity("Rome"))
                .thenThrow(new ExternalServiceException(
                        ExternalServiceException.FailureType.TIMEOUT,
                        "The request to Open-Meteo timed out.",
                        "The weather service took too long to respond. Please try again."
                ));

        mockMvc.perform(get("/api/weather").param("city", "Rome"))
                .andExpect(status().isGatewayTimeout())
                .andExpect(jsonPath("$.status").value(504))
                .andExpect(jsonPath("$.message").value("The weather service took too long to respond. Please try again."));
    }

    @Test
    void shouldReturnTooManyRequestsWhenProviderRateLimitIsExceeded() throws Exception {
        when(weatherService.getWeatherByCity("Rome"))
                .thenThrow(new ExternalServiceException(
                        ExternalServiceException.FailureType.RATE_LIMITED,
                        "Open-Meteo rate limit exceeded with HTTP 429.",
                        "The weather service is receiving too many requests right now. Please wait a moment and try again."
                ));

        mockMvc.perform(get("/api/weather").param("city", "Rome"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429))
                .andExpect(jsonPath("$.message").value("The weather service is receiving too many requests right now. Please wait a moment and try again."));
    }

    @Test
    void shouldReturnServiceUnavailableWhenProviderCannotBeReached() throws Exception {
        when(weatherService.getWeatherByCity("Rome"))
                .thenThrow(new ExternalServiceException(
                        ExternalServiceException.FailureType.NETWORK,
                        "A network error occurred while calling Open-Meteo.",
                        "The application could not reach the weather service. Check the connection and try again."
                ));

        mockMvc.perform(get("/api/weather").param("city", "Rome"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.message").value("The application could not reach the weather service. Check the connection and try again."));
    }

    @Test
    void shouldReturnBadGatewayWhenProviderSchemaChangesUnexpectedly() throws Exception {
        when(weatherService.getWeatherByCity("Rome"))
                .thenThrow(new ExternalServiceException(
                        ExternalServiceException.FailureType.INVALID_RESPONSE,
                        "Open-Meteo returned an incomplete weather response.",
                        "The weather service returned data in an unexpected format. Please try again later."
                ));

        mockMvc.perform(get("/api/weather").param("city", "Rome"))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.status").value(502))
                .andExpect(jsonPath("$.message").value("The weather service returned data in an unexpected format. Please try again later."));
    }

    @Test
    void shouldReturnReadableValidationMessageWhenCityParameterIsMissing() throws Exception {
        mockMvc.perform(get("/api/weather"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message").value("The city parameter is required."));
    }
}
