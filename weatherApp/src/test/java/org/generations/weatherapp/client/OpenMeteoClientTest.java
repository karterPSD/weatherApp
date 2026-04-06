package org.generations.weatherapp.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.SocketException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import org.generations.weatherapp.config.AppProperties;
import org.generations.weatherapp.dto.OpenMeteoGeocodingResponse;
import org.generations.weatherapp.dto.OpenMeteoWeatherResponse;
import org.generations.weatherapp.exception.ExternalServiceException;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link OpenMeteoClient}.
 *
 * <p>These tests isolate the client from the real network by mocking
 * {@link HttpClient}. This allows the project to verify URL handling, response
 * parsing, and exception mapping without depending on the real Open-Meteo API.</p>
 */
class OpenMeteoClientTest {

    private final HttpClient httpClient = mock(HttpClient.class);
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final AppProperties appProperties = new AppProperties(
            new AppProperties.OpenMeteoProperties("https://geocoding.example.test/v1/search", "https://forecast.example.test/v1/forecast"),
            new AppProperties.StorageProperties("target/test-history.json")
    );
    private final OpenMeteoClient openMeteoClient = new OpenMeteoClient(httpClient, objectMapper, appProperties);

    @Test
    void shouldParseGeocodingResponse() throws Exception {
        HttpResponse<String> response = mockStringResponse(200, """
                {
                  "results": [
                    {
                      "name": "Rome",
                      "country": "Italy",
                      "latitude": 41.9028,
                      "longitude": 12.4964
                    }
                  ]
                }
                """);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        OpenMeteoGeocodingResponse result = openMeteoClient.searchCity("Rome");

        assertEquals(1, result.results().size());
        assertEquals("Rome", result.results().get(0).name());
        assertEquals("Italy", result.results().get(0).country());
        assertEquals(41.9028, result.results().get(0).latitude(), 0.0001);
        assertEquals(12.4964, result.results().get(0).longitude(), 0.0001);
    }

    @Test
    void shouldWrapTimeoutAsGatewayTimeoutFailure() throws Exception {
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenThrow(new HttpTimeoutException("timeout"));

        ExternalServiceException exception = assertThrows(
                ExternalServiceException.class,
                () -> openMeteoClient.searchCity("Rome")
        );

        assertEquals(ExternalServiceException.FailureType.TIMEOUT, exception.getFailureType());
        assertEquals("The weather service took too long to respond. Please try again.", exception.getUserMessage());
        assertInstanceOf(HttpTimeoutException.class, exception.getCause());
    }

    @Test
    void shouldWrapServerErrorsAsUpstreamServerFailure() throws Exception {
        HttpResponse<String> response = mockStringResponse(503, "{\"error\":\"down\"}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        ExternalServiceException exception = assertThrows(
                ExternalServiceException.class,
                () -> openMeteoClient.fetchWeather(41.9, 12.4)
        );

        assertEquals(ExternalServiceException.FailureType.UPSTREAM_SERVER_ERROR, exception.getFailureType());
        assertEquals("The weather service is temporarily unavailable. Please try again in a moment.", exception.getUserMessage());
    }

    @Test
    void shouldParseDailyForecastAndRequestSevenDays() throws Exception {
        HttpResponse<String> response = mockStringResponse(200, """
                {
                  "current": {
                    "temperature_2m": 20.0,
                    "relative_humidity_2m": 60.0,
                    "apparent_temperature": 19.5,
                    "precipitation": 0.2,
                    "weather_code": 1,
                    "cloud_cover": 35.0,
                    "pressure_msl": 1015.4,
                    "wind_speed_10m": 14.7,
                    "wind_direction_10m": 180.0,
                    "wind_gusts_10m": 26.3
                  },
                  "daily": {
                    "time": ["2026-04-06", "2026-04-07"],
                    "temperature_2m_max": [22.0, 24.0],
                    "temperature_2m_min": [13.0, 15.0],
                    "precipitation_sum": [0.4, 1.2],
                    "wind_speed_10m_max": [18.0, 21.0],
                    "weather_code": [1, 3]
                  }
                }
                """);
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        OpenMeteoWeatherResponse result = openMeteoClient.fetchWeather(41.9, 12.4);

        ArgumentCaptor<HttpRequest> requestCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient).send(requestCaptor.capture(), any(HttpResponse.BodyHandler.class));
        URI uri = requestCaptor.getValue().uri();

        assertEquals(2, result.daily().time().size());
        assertEquals(24.0, result.daily().temperatureMax().get(1), 0.0001);
        assertTrue(uri.toString().contains("forecast_days=7"));
        assertTrue(uri.toString().contains("daily=weather_code,temperature_2m_max,temperature_2m_min"));
    }

    @Test
    void shouldWrapRateLimitAsTooManyRequestsFailure() throws Exception {
        HttpResponse<String> response = mockStringResponse(429, "{\"error\":\"rate_limited\"}");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        ExternalServiceException exception = assertThrows(
                ExternalServiceException.class,
                () -> openMeteoClient.searchCity("Rome")
        );

        assertEquals(ExternalServiceException.FailureType.RATE_LIMITED, exception.getFailureType());
        assertEquals("The weather service is receiving too many requests right now. Please wait a moment and try again.", exception.getUserMessage());
    }

    @Test
    void shouldWrapConnectivityProblemsAsNetworkFailure() throws Exception {
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenThrow(new ConnectException("Connection refused"));

        ExternalServiceException exception = assertThrows(
                ExternalServiceException.class,
                () -> openMeteoClient.fetchWeather(41.9, 12.4)
        );

        assertEquals(ExternalServiceException.FailureType.NETWORK, exception.getFailureType());
        assertEquals("The application could not reach the weather service. Check the connection and try again.", exception.getUserMessage());
        assertInstanceOf(ConnectException.class, exception.getCause());
    }

    @Test
    void shouldWrapUnstableConnectionAsNetworkFailure() throws Exception {
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class)))
                .thenThrow(new SocketException("Connection reset"));

        ExternalServiceException exception = assertThrows(
                ExternalServiceException.class,
                () -> openMeteoClient.fetchWeather(41.9, 12.4)
        );

        assertEquals(ExternalServiceException.FailureType.NETWORK, exception.getFailureType());
        assertEquals("The application could not reach the weather service. Check the connection and try again.", exception.getUserMessage());
        assertInstanceOf(SocketException.class, exception.getCause());
    }

    @Test
    void shouldWrapInvalidJsonAsInvalidResponseFailure() throws Exception {
        HttpResponse<String> response = mockStringResponse(200, "{invalid-json");
        when(httpClient.send(any(HttpRequest.class), any(HttpResponse.BodyHandler.class))).thenReturn(response);

        ExternalServiceException exception = assertThrows(
                ExternalServiceException.class,
                () -> openMeteoClient.searchCity("Rome")
        );

        assertEquals(ExternalServiceException.FailureType.INVALID_RESPONSE, exception.getFailureType());
        assertEquals("The weather service returned an unreadable response. Please try again later.", exception.getUserMessage());
        assertInstanceOf(IOException.class, exception.getCause());
    }

    @SuppressWarnings("unchecked")
    /**
     * Creates a mocked {@link HttpResponse} with the supplied status code and body.
     *
     * @param statusCode HTTP status code to simulate
     * @param body response body to simulate
     * @return mocked HTTP response
     */
    private HttpResponse<String> mockStringResponse(int statusCode, String body) {
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(statusCode);
        when(response.body()).thenReturn(body);
        return response;
    }
}
