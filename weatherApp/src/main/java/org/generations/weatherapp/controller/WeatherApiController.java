package org.generations.weatherapp.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.generations.weatherapp.model.WeatherResponse;
import org.generations.weatherapp.service.WeatherService;
import org.generations.weatherapp.util.CityQueryRules;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST controller that exposes the weather lookup endpoint.
 *
 * <p>A REST controller returns data, usually JSON, instead of rendering HTML.
 * In this project the frontend JavaScript calls this controller to retrieve
 * weather information for the city entered by the user.</p>
 *
 * <p>Validation happens directly on the incoming request parameter. This means
 * malformed input can be rejected before the service layer performs external
 * API calls.</p>
 */
@Validated
@RestController
@RequestMapping("/api/weather")
public class WeatherApiController {

    private final WeatherService weatherService;

    /**
     * Creates the controller with its business service dependency.
     *
     * @param weatherService service that performs validation, lookup, mapping, and persistence
     */
    public WeatherApiController(WeatherService weatherService) {
        this.weatherService = weatherService;
    }

    /**
     * Returns the weather data for the requested city.
     *
     * <p>The {@code city} parameter is validated through Jakarta Bean Validation
     * annotations:</p>
     *
     * <p>{@code @NotBlank} rejects empty input, {@code @Size} limits the length,
     * and {@code @Pattern} accepts only characters described by the shared
     * {@link CityQueryRules}. If validation fails, Spring raises an exception
     * that is later converted into a JSON error by the global exception handler.</p>
     *
     * @param city city name received from the {@code ?city=} query parameter
     * @return structured JSON payload ready for the frontend
     */
    @GetMapping
    public WeatherResponse getWeather(
            @RequestParam
            @NotBlank(message = CityQueryRules.BLANK_CITY_MESSAGE)
            @Size(max = CityQueryRules.MAX_CITY_LENGTH, message = CityQueryRules.CITY_TOO_LONG_MESSAGE)
            @Pattern(
                    regexp = CityQueryRules.SUPPORTED_CITY_PATTERN,
                    message = CityQueryRules.UNSUPPORTED_CITY_MESSAGE
            )
            String city
    ) {
        return weatherService.getWeatherByCity(city);
    }
}
