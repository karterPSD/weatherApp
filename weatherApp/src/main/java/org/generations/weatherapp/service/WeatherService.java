package org.generations.weatherapp.service;

import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.generations.weatherapp.client.OpenMeteoClient;
import org.generations.weatherapp.dto.OpenMeteoGeocodingResponse;
import org.generations.weatherapp.dto.OpenMeteoWeatherResponse;
import org.generations.weatherapp.exception.CityNotFoundException;
import org.generations.weatherapp.exception.ExternalServiceException;
import org.generations.weatherapp.model.Coordinates;
import org.generations.weatherapp.model.DailyForecast;
import org.generations.weatherapp.model.DailyTemperature;
import org.generations.weatherapp.model.Location;
import org.generations.weatherapp.model.Temperature;
import org.generations.weatherapp.model.WeatherDetails;
import org.generations.weatherapp.model.WeatherResponse;
import org.generations.weatherapp.repository.WeatherHistoryRepository;
import org.generations.weatherapp.util.CityQueryRules;
import org.generations.weatherapp.util.TemperatureConverter;
import org.generations.weatherapp.util.WeatherCodeMapper;
import org.springframework.stereotype.Service;

/**
 * Main business service that orchestrates the complete weather lookup workflow.
 *
 * <p>This class is the center of the application's use case. It receives a city
 * name, validates it, asks the external client for location and weather data,
 * converts the provider-specific payloads into the application's own models,
 * and persists the successful result to local history.</p>
 *
 * <p>For developers learning layered applications: the controller handles HTTP,
 * the client handles external API calls, the repository handles persistence,
 * and this service coordinates those parts to deliver the business result.</p>
 */
@Service
public class WeatherService {

    static final Duration CACHE_TTL = Duration.ofHours(1);

    private final OpenMeteoClient openMeteoClient;
    private final WeatherHistoryRepository weatherHistoryRepository;
    private final Clock clock;
    private final Map<String, CacheEntry> responseCache = new ConcurrentHashMap<>();

    /**
     * Creates the service with the collaborators it needs.
     *
     * @param openMeteoClient client used to call the external Open-Meteo APIs
     * @param weatherHistoryRepository repository used to store successful searches
     * @param clock clock used to generate timestamps in a testable way
     */
    public WeatherService(
            OpenMeteoClient openMeteoClient,
            WeatherHistoryRepository weatherHistoryRepository,
            Clock clock
    ) {
        this.openMeteoClient = openMeteoClient;
        this.weatherHistoryRepository = weatherHistoryRepository;
        this.clock = clock;
    }

    /**
     * Retrieves weather data for a city and returns the final application response.
     *
     * <p>The workflow is composed of clear steps:
     * normalize and validate the input, resolve the city into coordinates,
     * request the current weather and weekly forecast for those coordinates,
     * transform the provider data into internal models, save the successful
     * result, and finally return the assembled response. Successful results are
     * cached for one hour so repeated searches for the same city can be served
     * without calling the upstream provider again.</p>
     *
     * @param city city name provided by the caller
     * @return structured weather response ready for the REST API and history file
     */
    public WeatherResponse getWeatherByCity(String city) {
        String normalizedCity = CityQueryRules.normalizeValidatedCity(city);
        WeatherResponse cachedResponse = getCachedResponse(normalizedCity);
        if (cachedResponse != null) {
            return cachedResponse;
        }

        OpenMeteoGeocodingResponse geocodingResponse = openMeteoClient.searchCity(normalizedCity);
        OpenMeteoGeocodingResponse.GeocodingResult locationMatch = extractFirstResult(normalizedCity, geocodingResponse);

        OpenMeteoWeatherResponse weatherResponse = openMeteoClient.fetchWeather(
                locationMatch.latitude(),
                locationMatch.longitude()
        );

        WeatherResponse result = buildWeatherResponse(normalizedCity, locationMatch, weatherResponse);

        weatherHistoryRepository.save(result);
        responseCache.put(normalizedCity, new CacheEntry(result, result.retrievedAt()));
        return result;
    }

    /**
     * Builds the final application response from the normalized city and provider payloads.
     *
     * @param normalizedCity normalized city query used for the lookup
     * @param locationMatch selected geocoding result returned by Open-Meteo
     * @param weatherResponse weather DTO returned by Open-Meteo
     * @return fully assembled application response
     */
    private WeatherResponse buildWeatherResponse(
            String normalizedCity,
            OpenMeteoGeocodingResponse.GeocodingResult locationMatch,
            OpenMeteoWeatherResponse weatherResponse
    ) {
        double temperatureCelsius = extractTemperature(weatherResponse);
        WeatherDetails weatherDetails = extractWeatherDetails(weatherResponse);
        List<DailyForecast> weeklyForecast = extractWeeklyForecast(weatherResponse);

        return new WeatherResponse(
                normalizedCity,
                new Location(
                        locationMatch.name(),
                        locationMatch.country(),
                        new Coordinates(locationMatch.latitude(), locationMatch.longitude())
                ),
                new Temperature(temperatureCelsius, TemperatureConverter.toFahrenheit(temperatureCelsius)),
                weatherDetails,
                weeklyForecast,
                "Open-Meteo",
                OffsetDateTime.now(clock)
        );
    }

    /**
     * Extracts the first geocoding result and verifies that the required fields exist.
     *
     * <p>The Open-Meteo geocoding API can return zero or many matches. This
     * application currently uses the first result only. Before doing so, it
     * verifies that latitude, longitude, and location name are present.</p>
     *
     * @param city normalized city name, used only in error messages
     * @param response geocoding DTO returned by Open-Meteo
     * @return first valid geocoding result
     */
    private OpenMeteoGeocodingResponse.GeocodingResult extractFirstResult(
            String city,
            OpenMeteoGeocodingResponse response
    ) {
        if (response.results() == null || response.results().isEmpty()) {
            throw new CityNotFoundException("No location was found for city: " + city);
        }

        OpenMeteoGeocodingResponse.GeocodingResult result = response.results().get(0);
        if (result.latitude() == null || result.longitude() == null || result.name() == null) {
            throw invalidProviderResponse("Open-Meteo returned an incomplete geocoding response.");
        }
        return result;
    }

    /**
     * Reads the main temperature from the provider response.
     *
     * <p>The application treats this field as mandatory because it is one of the
     * core values displayed to the user.</p>
     *
     * @param response weather DTO returned by Open-Meteo
     * @return current temperature in Celsius
     */
    private double extractTemperature(OpenMeteoWeatherResponse response) {
        if (response.current() == null || response.current().temperature2m() == null) {
            throw invalidProviderResponse("Open-Meteo returned an incomplete weather response.");
        }
        return response.current().temperature2m();
    }

    /**
     * Converts the provider weather payload into the application's detail model.
     *
     * <p>This method is where the external schema is translated into the
     * internal {@link WeatherDetails} record. It also enriches the data by
     * converting the numeric weather code into a human-readable description.</p>
     *
     * @param response weather DTO returned by Open-Meteo
     * @return structured weather details used by the frontend and persisted JSON
     */
    private WeatherDetails extractWeatherDetails(OpenMeteoWeatherResponse response) {
        if (response.current() == null) {
            throw invalidProviderResponse("Open-Meteo returned an incomplete weather response.");
        }

        OpenMeteoWeatherResponse.CurrentWeatherPayload current = response.current();
        int weatherCode = current.weatherCode() != null ? current.weatherCode() : -1;

        return new WeatherDetails(
                requireDouble(current.apparentTemperature(), "apparent_temperature"),
                requireDouble(current.relativeHumidity2m(), "relative_humidity_2m"),
                requireDouble(current.windSpeed10m(), "wind_speed_10m"),
                weatherCode,
                WeatherCodeMapper.describe(weatherCode)
        );
    }

    /**
     * Converts the provider daily arrays into the application's weekly forecast model.
     *
     * <p>The Open-Meteo daily forecast uses one array per field. The service
     * validates that these arrays exist and stay aligned, then groups each
     * position into a single {@link DailyForecast} record.</p>
     *
     * @param response weather DTO returned by Open-Meteo
     * @return weekly forecast ready for API consumers and history storage
     */
    private List<DailyForecast> extractWeeklyForecast(OpenMeteoWeatherResponse response) {
        OpenMeteoWeatherResponse.DailyWeatherPayload daily = response.daily();
        if (daily == null) {
            throw invalidProviderResponse("Open-Meteo returned an incomplete daily forecast response.");
        }

        List<String> dates = requireList(daily.time(), "daily.time");
        List<Double> maxTemperatures = requireList(daily.temperatureMax(), "daily.temperature_2m_max");
        List<Double> minTemperatures = requireList(daily.temperatureMin(), "daily.temperature_2m_min");
        List<Integer> weatherCodes = requireList(daily.weatherCode(), "daily.weather_code");

        int expectedSize = dates.size();
        if (expectedSize == 0
                || maxTemperatures.size() != expectedSize
                || minTemperatures.size() != expectedSize
                || weatherCodes.size() != expectedSize) {
            throw invalidProviderResponse("Open-Meteo returned daily forecast arrays with inconsistent sizes.");
        }

        List<DailyForecast> forecast = new ArrayList<>(expectedSize);
        for (int index = 0; index < expectedSize; index++) {
            String date = dates.get(index);
            validateIsoDate(date);

            double minimumCelsius = requireListValue(minTemperatures.get(index), "daily.temperature_2m_min");
            double maximumCelsius = requireListValue(maxTemperatures.get(index), "daily.temperature_2m_max");

            Integer weatherCodeValue = weatherCodes.get(index);
            if (weatherCodeValue == null) {
                throw invalidProviderResponse("Open-Meteo did not return the field: daily.weather_code");
            }

            forecast.add(new DailyForecast(
                    date,
                    new DailyTemperature(
                            minimumCelsius,
                            maximumCelsius,
                            TemperatureConverter.toFahrenheit(minimumCelsius),
                            TemperatureConverter.toFahrenheit(maximumCelsius)
                    ),
                    weatherCodeValue,
                    WeatherCodeMapper.describe(weatherCodeValue)
            ));
        }

        return forecast;
    }

    /**
     * Returns a cached response when the city was already resolved within the last hour.
     *
     * @param normalizedCity normalized city query used as cache key
     * @return cached weather response or {@code null} when missing or expired
     */
    private WeatherResponse getCachedResponse(String normalizedCity) {
        CacheEntry cachedEntry = responseCache.get(normalizedCity);
        if (cachedEntry == null) {
            return null;
        }

        OffsetDateTime now = OffsetDateTime.now(clock);
        if (cachedEntry.retrievedAt().plus(CACHE_TTL).isAfter(now)) {
            return cachedEntry.response();
        }

        responseCache.remove(normalizedCity);
        return null;
    }

    /**
     * Ensures a required numeric provider field is present.
     *
     * <p>Provider DTO fields are nullable to reflect the raw external payload.
     * The application, however, requires certain values to exist. This helper
     * keeps the null-check logic small and reusable.</p>
     *
     * @param value numeric value read from the provider response
     * @param fieldName provider field name used in error messages
     * @return validated numeric value
     */
    private double requireDouble(Double value, String fieldName) {
        if (value == null) {
            throw invalidProviderResponse("Open-Meteo did not return the field: " + fieldName);
        }
        return value;
    }

    /**
     * Ensures a required provider list exists.
     *
     * @param values list read from the provider response
     * @param fieldName provider field name used in error messages
     * @param <T> list element type
     * @return validated list
     */
    private <T> List<T> requireList(List<T> values, String fieldName) {
        if (values == null) {
            throw invalidProviderResponse("Open-Meteo did not return the field: " + fieldName);
        }
        return values;
    }

    /**
     * Ensures a required numeric value inside a provider list exists.
     *
     * @param value list element read from the provider response
     * @param fieldName provider field name used in error messages
     * @return validated numeric value
     */
    private double requireListValue(Double value, String fieldName) {
        if (value == null) {
            throw invalidProviderResponse("Open-Meteo did not return the field: " + fieldName);
        }
        return value;
    }

    /**
     * Validates that the provider date uses ISO local date format.
     *
     * @param date date string returned by the provider
     */
    private void validateIsoDate(String date) {
        if (date == null) {
            throw invalidProviderResponse("Open-Meteo did not return the field: daily.time");
        }

        try {
            LocalDate.parse(date);
        } catch (DateTimeParseException exception) {
            throw invalidProviderResponse("Open-Meteo returned an invalid daily forecast date.");
        }
    }

    /**
     * Creates a standardized exception for incomplete or malformed provider data.
     *
     * @param message technical explanation of the invalid provider response
     * @return categorized exception with a safe user-facing message
     */
    private ExternalServiceException invalidProviderResponse(String message) {
        return new ExternalServiceException(
                ExternalServiceException.FailureType.INVALID_RESPONSE,
                message,
                "The weather service returned data in an unexpected format. Please try again later."
        );
    }

    /**
     * Internal cache entry used to keep a response together with its timestamp.
     *
     * @param response cached weather response
     * @param retrievedAt time at which the response was originally assembled
     */
    private record CacheEntry(WeatherResponse response, OffsetDateTime retrievedAt) {
    }
}
