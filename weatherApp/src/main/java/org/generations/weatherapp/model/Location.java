package org.generations.weatherapp.model;

/**
 * Immutable model containing the resolved location information returned by the application.
 *
 * <p>After the user types a city name, the external geocoding API resolves it
 * into a normalized location. This record stores the main pieces of that
 * result in a format that is easy for the frontend to consume.</p>
 *
 * @param city resolved city name chosen by the provider
 * @param country country associated with the resolved city
 * @param coordinates geographic coordinates used to retrieve the weather data
 */
public record Location(String city, String country, Coordinates coordinates) {
}
