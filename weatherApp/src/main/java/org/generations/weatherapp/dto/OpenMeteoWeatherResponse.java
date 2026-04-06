package org.generations.weatherapp.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * DTO representing the current and daily weather payload returned by Open-Meteo.
 *
 * <p>Only the JSON fields required by this application are declared. Any extra
 * fields sent by the provider are ignored. This keeps the mapping focused and
 * reduces the amount of code developers need to understand.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OpenMeteoWeatherResponse(
        @JsonProperty("current") CurrentWeatherPayload current,
        @JsonProperty("current_units") CurrentUnitsPayload currentUnits,
        @JsonProperty("daily") DailyWeatherPayload daily,
        @JsonProperty("daily_units") DailyUnitsPayload dailyUnits
) {

    /**
     * DTO containing the numeric weather measurements for the current moment.
     *
     * <p>The values are declared as wrapper types such as {@link Double} instead
     * of primitive {@code double}. This allows them to be {@code null} when the
     * provider omits a field. The service layer later validates which fields are
     * mandatory for the application to work correctly.</p>
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CurrentWeatherPayload(
            @JsonProperty("temperature_2m") Double temperature2m,
            @JsonProperty("relative_humidity_2m") Double relativeHumidity2m,
            @JsonProperty("apparent_temperature") Double apparentTemperature,
            @JsonProperty("precipitation") Double precipitation,
            @JsonProperty("weather_code") Integer weatherCode,
            @JsonProperty("cloud_cover") Double cloudCover,
            @JsonProperty("pressure_msl") Double pressureMsl,
            @JsonProperty("wind_speed_10m") Double windSpeed10m,
            @JsonProperty("wind_direction_10m") Double windDirection10m,
            @JsonProperty("wind_gusts_10m") Double windGusts10m
    ) {
    }

    /**
     * DTO containing the unit labels associated with the current weather values.
     *
     * <p>The project does not currently expose these units in its own API, but
     * keeping them available makes the integration easier to extend and helps
     * developers understand the meaning of the provider fields.</p>
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CurrentUnitsPayload(
            @JsonProperty("temperature_2m") String temperature2m,
            @JsonProperty("relative_humidity_2m") String relativeHumidity2m,
            @JsonProperty("apparent_temperature") String apparentTemperature,
            @JsonProperty("precipitation") String precipitation,
            @JsonProperty("cloud_cover") String cloudCover,
            @JsonProperty("pressure_msl") String pressureMsl,
            @JsonProperty("wind_speed_10m") String windSpeed10m,
            @JsonProperty("wind_direction_10m") String windDirection10m,
            @JsonProperty("wind_gusts_10m") String windGusts10m
    ) {
    }

    /**
     * DTO containing the daily forecast arrays returned by Open-Meteo.
     *
     * <p>The provider sends one array per daily field. The service layer later
     * verifies that these arrays are complete and aligned before mapping them
     * into the application's own forecast model.</p>
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DailyWeatherPayload(
            @JsonProperty("time") java.util.List<String> time,
            @JsonProperty("temperature_2m_max") java.util.List<Double> temperatureMax,
            @JsonProperty("temperature_2m_min") java.util.List<Double> temperatureMin,
            @JsonProperty("precipitation_sum") java.util.List<Double> precipitationSum,
            @JsonProperty("wind_speed_10m_max") java.util.List<Double> windSpeedMax,
            @JsonProperty("weather_code") java.util.List<Integer> weatherCode
    ) {
    }

    /**
     * DTO containing the unit labels associated with the daily forecast values.
     *
     * <p>The application does not currently expose these values directly, but
     * keeping them available documents the upstream schema and supports future
     * changes.</p>
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record DailyUnitsPayload(
            @JsonProperty("temperature_2m_max") String temperatureMax,
            @JsonProperty("temperature_2m_min") String temperatureMin,
            @JsonProperty("precipitation_sum") String precipitationSum,
            @JsonProperty("wind_speed_10m_max") String windSpeedMax
    ) {
    }
}
