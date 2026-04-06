package org.generations.weatherapp.model;

/**
 * Immutable model describing the geographic coordinates of a resolved location.
 *
 * <p>This is part of the application's own response model, not the raw provider
 * payload. It appears inside the final JSON returned to the frontend and inside
 * the search history file stored on disk.</p>
 *
 * @param latitude north/south position of the location in decimal degrees
 * @param longitude east/west position of the location in decimal degrees
 */
public record Coordinates(double latitude, double longitude) {
}
