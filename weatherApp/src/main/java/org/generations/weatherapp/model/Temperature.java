package org.generations.weatherapp.model;

/**
 * Immutable model containing the current temperature in two units.
 *
 * <p>The provider returns the base value in Celsius. The application keeps that
 * original value and also calculates Fahrenheit locally so the response is more
 * immediately useful to different audiences.</p>
 *
 * @param celsius temperature returned by Open-Meteo in degrees Celsius
 * @param fahrenheit same temperature converted by the application into Fahrenheit
 */
public record Temperature(double celsius, double fahrenheit) {
}
