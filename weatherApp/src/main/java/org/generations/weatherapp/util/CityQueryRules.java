package org.generations.weatherapp.util;

/**
 * Shared validation and normalization rules for city queries.
 *
 * <p>The same city input rules are used by both the controller layer and the
 * service layer. Keeping them in one place avoids duplicated regular
 * expressions, duplicated length limits, and inconsistent validation behavior.</p>
 */
public final class CityQueryRules {

    /**
     * Maximum number of characters accepted for a city query.
     */
    public static final int MAX_CITY_LENGTH = 100;

    /**
     * Regular expression that accepts letters, spaces, dots, apostrophes, and hyphens.
     */
    public static final String SUPPORTED_CITY_PATTERN = "^[\\p{L}\\p{M} .'-]+$";

    /**
     * Shared validation message for blank city values.
     */
    public static final String BLANK_CITY_MESSAGE = "The city parameter must not be blank.";

    /**
     * Shared validation message for overlong city values.
     */
    public static final String CITY_TOO_LONG_MESSAGE = "The city parameter must be at most 100 characters long.";

    /**
     * Shared validation message for unsupported city characters.
     */
    public static final String UNSUPPORTED_CITY_MESSAGE = "The city parameter contains unsupported characters.";

    private CityQueryRules() {
    }

    /**
     * Normalizes and validates a city query.
     *
     * <p>The method trims leading and trailing spaces, collapses repeated inner
     * whitespace into single spaces, and then applies the shared validation
     * rules used throughout the application.</p>
     *
     * @param rawCity raw city string received from a caller
     * @return normalized city name ready for lookups
     */
    public static String normalizeValidatedCity(String rawCity) {
        if (rawCity == null || rawCity.isBlank()) {
            throw new IllegalArgumentException(BLANK_CITY_MESSAGE);
        }

        String normalizedCity = rawCity.trim().replaceAll("\\s+", " ");
        if (normalizedCity.length() > MAX_CITY_LENGTH) {
            throw new IllegalArgumentException(CITY_TOO_LONG_MESSAGE);
        }
        if (!normalizedCity.matches(SUPPORTED_CITY_PATTERN)) {
            throw new IllegalArgumentException(UNSUPPORTED_CITY_MESSAGE);
        }
        return normalizedCity;
    }
}
