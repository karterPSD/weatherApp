package org.generations.weatherapp.model;

/**
 * Immutable model representing one day of forecast data.
 *
 * <p>Instead of exposing the provider's parallel arrays directly, the
 * application reshapes the weekly forecast into one record per day. This makes
 * the JSON response easier to consume from both the frontend and the history
 * file.</p>
 *
 * @param date forecast date in ISO-8601 format
 * @param temperature forecast minimum and maximum temperatures
 * @param weatherCode raw numeric Open-Meteo weather code
 * @param weatherDescription readable weather description derived from the code
 */
public record DailyForecast(
        String date,
        DailyTemperature temperature,
        int weatherCode,
        String weatherDescription
) {
}
