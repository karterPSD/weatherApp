package org.generations.weatherapp.exception;

/**
 * Exception used for failures caused by external systems or technical integration issues.
 *
 * <p>This project communicates with third-party APIs and also writes data to a
 * local JSON file. Problems in those operations are technical concerns that the
 * rest of the application should handle in a uniform way. This exception
 * provides that common abstraction.</p>
 *
 * <p>In addition to the normal exception message, this type stores:
 * a failure category used for HTTP status mapping and a user-friendly message
 * that is safe to expose to API consumers.</p>
 */
public class ExternalServiceException extends RuntimeException {

    private final FailureType failureType;
    private final String userMessage;

    /**
     * Categories used by higher layers to translate technical failures into stable HTTP responses.
     */
    public enum FailureType {
        GENERIC,
        RATE_LIMITED,
        TIMEOUT,
        NETWORK,
        UPSTREAM_SERVER_ERROR,
        INVALID_RESPONSE
    }

    /**
     * Creates a generic external failure with the same text for technical and user messages.
     *
     * @param message explanation of the failure
     */
    public ExternalServiceException(String message) {
        this(FailureType.GENERIC, message, message, null);
    }

    /**
     * Creates a generic external failure and stores the original cause.
     *
     * @param message explanation of the failure
     * @param cause original exception that triggered this error
     */
    public ExternalServiceException(String message, Throwable cause) {
        this(FailureType.GENERIC, message, message, cause);
    }

    /**
     * Creates a categorized external failure without an explicit cause.
     *
     * @param failureType category used later to choose the HTTP status
     * @param message technical message intended for logs or debugging
     * @param userMessage safe message intended for the frontend or API consumers
     */
    public ExternalServiceException(FailureType failureType, String message, String userMessage) {
        this(failureType, message, userMessage, null);
    }

    /**
     * Creates a categorized external failure with full detail.
     *
     * @param failureType category used later to choose the HTTP status
     * @param message technical message intended for logs or debugging
     * @param userMessage safe message intended for the frontend or API consumers
     * @param cause original exception that triggered this error
     */
    public ExternalServiceException(
            FailureType failureType,
            String message,
            String userMessage,
            Throwable cause
    ) {
        super(message, cause);
        this.failureType = failureType;
        this.userMessage = userMessage;
    }

    /**
     * Returns the high-level category of the failure.
     *
     * @return failure category used by the global exception handler
     */
    public FailureType getFailureType() {
        return failureType;
    }

    /**
     * Returns the message that can be shown to end users safely.
     *
     * @return user-facing error message
     */
    public String getUserMessage() {
        return userMessage;
    }
}
