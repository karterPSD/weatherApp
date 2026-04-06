package org.generations.weatherapp.model;

/**
 * Immutable model representing a daily temperature range in two units.
 *
 * <p>The current weather response already exposes both Celsius and Fahrenheit.
 * This record keeps the weekly forecast consistent by exposing the minimum and
 * maximum temperatures in the same units.</p>
 *
 * @param minCelsius forecast minimum temperature in Celsius
 * @param maxCelsius forecast maximum temperature in Celsius
 * @param minFahrenheit forecast minimum temperature in Fahrenheit
 * @param maxFahrenheit forecast maximum temperature in Fahrenheit
 */
public record DailyTemperature(
        double minCelsius,
        double maxCelsius,
        double minFahrenheit,
        double maxFahrenheit
) {
}
