package org.generations.weatherapp.model;

/**
 * Immutable model grouping the secondary weather details shown in the UI.
 *
 * <p>This record contains only the essential current-weather metrics shown in
 * the streamlined UI: perceived temperature, humidity, wind, and the weather
 * condition description. Keeping this model compact reduces payload size and
 * avoids exposing unused provider fields.</p>
 *
 * @param apparentTemperatureCelsius perceived temperature in Celsius, often called "feels like"
 * @param relativeHumidity current relative humidity percentage
 * @param windSpeedKmh wind speed in kilometers per hour
 * @param weatherCode raw numeric weather code returned by Open-Meteo
 * @param weatherDescription readable description derived from the weather code
 */
public record WeatherDetails(
        double apparentTemperatureCelsius,
        double relativeHumidity,
        double windSpeedKmh,
        int weatherCode,
        String weatherDescription
) {
}
