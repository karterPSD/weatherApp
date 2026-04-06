package org.generations.weatherapp.util;

import java.util.Map;

/**
 * Utility class that translates Open-Meteo numeric weather codes into readable text.
 *
 * <p>The external API returns compact numeric codes such as {@code 0} or
 * {@code 63}. Those codes are useful for machines but not ideal for people
 * reading the UI or the API response. This helper converts them into short
 * English descriptions.</p>
 */
public final class WeatherCodeMapper {

    private static final Map<Integer, String> WEATHER_DESCRIPTIONS = Map.ofEntries(
            Map.entry(0, "Clear sky"),
            Map.entry(1, "Mainly clear"),
            Map.entry(2, "Partly cloudy"),
            Map.entry(3, "Overcast"),
            Map.entry(45, "Fog"),
            Map.entry(48, "Depositing rime fog"),
            Map.entry(51, "Light drizzle"),
            Map.entry(53, "Moderate drizzle"),
            Map.entry(55, "Dense drizzle"),
            Map.entry(56, "Light freezing drizzle"),
            Map.entry(57, "Dense freezing drizzle"),
            Map.entry(61, "Slight rain"),
            Map.entry(63, "Moderate rain"),
            Map.entry(65, "Heavy rain"),
            Map.entry(66, "Light freezing rain"),
            Map.entry(67, "Heavy freezing rain"),
            Map.entry(71, "Slight snow fall"),
            Map.entry(73, "Moderate snow fall"),
            Map.entry(75, "Heavy snow fall"),
            Map.entry(77, "Snow grains"),
            Map.entry(80, "Slight rain showers"),
            Map.entry(81, "Moderate rain showers"),
            Map.entry(82, "Violent rain showers"),
            Map.entry(85, "Slight snow showers"),
            Map.entry(86, "Heavy snow showers"),
            Map.entry(95, "Thunderstorm"),
            Map.entry(96, "Thunderstorm with slight hail"),
            Map.entry(99, "Thunderstorm with heavy hail")
    );

    /**
     * Private constructor to prevent accidental instantiation.
     */
    private WeatherCodeMapper() {
    }

    /**
     * Resolves a weather code to a human-readable description.
     *
     * <p>If the provider sends a code that is not present in the local mapping,
     * the method returns a safe fallback description instead of failing.</p>
     *
     * @param weatherCode raw numeric code returned by Open-Meteo
     * @return readable description associated with the code, or a fallback text
     */
    public static String describe(int weatherCode) {
        return WEATHER_DESCRIPTIONS.getOrDefault(weatherCode, "Unknown conditions");
    }
}
