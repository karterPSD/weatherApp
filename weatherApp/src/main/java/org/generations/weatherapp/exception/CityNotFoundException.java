package org.generations.weatherapp.exception;

/**
 * Exception thrown when a user asks for a city that cannot be resolved.
 *
 * <p>This is considered a business-level problem rather than a technical crash.
 * The application understands this case and converts it into a clear HTTP 404
 * response instead of returning a generic server error.</p>
 */
public class CityNotFoundException extends RuntimeException {

    /**
     * Creates the exception with a descriptive message.
     *
     * @param message explanation of why no valid city match was found
     */
    public CityNotFoundException(String message) {
        super(message);
    }
}
