package org.generations.weatherapp.util;

/**
 * Utility class containing temperature conversion formulas.
 *
 * <p>A utility class is a class made only of reusable static methods. It does
 * not store state and is not meant to be instantiated. Keeping formulas here
 * avoids repeating calculation logic in controllers or services.</p>
 */
public final class TemperatureConverter {

    /**
     * Private constructor to prevent accidental instantiation.
     */
    private TemperatureConverter() {
    }

    /**
     * Converts a Celsius temperature into Fahrenheit.
     *
     * <p>The formula used is {@code (celsius * 9 / 5) + 32}.</p>
     *
     * @param celsius temperature expressed in degrees Celsius
     * @return same temperature expressed in degrees Fahrenheit
     */
    public static double toFahrenheit(double celsius) {
        return (celsius * 9.0 / 5.0) + 32.0;
    }
}
