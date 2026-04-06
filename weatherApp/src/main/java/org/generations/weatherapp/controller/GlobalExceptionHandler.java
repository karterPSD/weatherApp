package org.generations.weatherapp.controller;

import jakarta.validation.ConstraintViolationException;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;
import org.generations.weatherapp.exception.CityNotFoundException;
import org.generations.weatherapp.exception.ExternalServiceException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Central place where exceptions are converted into consistent JSON responses.
 *
 * <p>Without a global handler, each controller would need to repeat the same
 * error-to-HTTP-response logic. This class avoids duplication and guarantees
 * that the frontend receives a predictable structure whenever something fails.</p>
 *
 * <p>For junior developers: think of this class as the project's translation
 * layer between Java exceptions and REST API error payloads.</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handles the case where a city name cannot be resolved by the provider.
     *
     * @param exception business exception raised by the service layer
     * @return JSON response with HTTP 404 and a readable message
     */
    @ExceptionHandler(CityNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleCityNotFound(CityNotFoundException exception) {
        return buildError(HttpStatus.NOT_FOUND, exception.getMessage());
    }

    /**
     * Handles failures related to the external weather provider or other upstream systems.
     *
     * <p>The same exception type can represent multiple categories of failures,
     * so this handler delegates the final HTTP status choice to
     * {@link #resolveStatus(ExternalServiceException)}.</p>
     *
     * @param exception categorized integration exception
     * @return JSON response whose status depends on the failure type
     */
    @ExceptionHandler(ExternalServiceException.class)
    public ResponseEntity<Map<String, Object>> handleExternalService(ExternalServiceException exception) {
        return buildError(resolveStatus(exception), exception.getUserMessage());
    }

    /**
     * Handles invalid input and request validation problems.
     *
     * <p>Different parts of Spring can throw different validation exceptions.
     * Grouping them here ensures they all lead to the same HTTP 400 response.</p>
     *
     * @param exception validation-related exception raised during request processing
     * @return JSON response with HTTP 400
     */
    @ExceptionHandler({
            MethodArgumentNotValidException.class,
            BindException.class,
            ConstraintViolationException.class,
            MissingServletRequestParameterException.class,
            IllegalArgumentException.class
    })
    public ResponseEntity<Map<String, Object>> handleValidation(Exception exception) {
        return buildError(HttpStatus.BAD_REQUEST, extractValidationMessage(exception));
    }

    /**
     * Handles any unexpected error not matched by more specific handlers.
     *
     * @param exception unexpected exception not covered elsewhere
     * @return JSON response with HTTP 500
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleUnexpected(Exception exception) {
        return buildError(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred.");
    }

    /**
     * Builds the JSON body returned for every API error.
     *
     * <p>The body always contains the timestamp, numeric status code, standard
     * HTTP reason phrase, and a human-readable message. Keeping the structure
     * stable makes frontend code simpler and easier to test.</p>
     *
     * @param status HTTP status that should be returned
     * @param message human-readable explanation of the problem
     * @return response entity containing the standardized error body
     */
    private ResponseEntity<Map<String, Object>> buildError(HttpStatus status, String message) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", OffsetDateTime.now());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message);
        return ResponseEntity.status(status).body(body);
    }

    /**
     * Maps a categorized upstream failure to the most appropriate HTTP status.
     *
     * @param exception external service exception containing the failure category
     * @return HTTP status that best represents the problem to API clients
     */
    private HttpStatus resolveStatus(ExternalServiceException exception) {
        return switch (exception.getFailureType()) {
            case RATE_LIMITED -> HttpStatus.TOO_MANY_REQUESTS;
            case TIMEOUT -> HttpStatus.GATEWAY_TIMEOUT;
            case NETWORK -> HttpStatus.SERVICE_UNAVAILABLE;
            case UPSTREAM_SERVER_ERROR, INVALID_RESPONSE, GENERIC -> HttpStatus.BAD_GATEWAY;
        };
    }

    /**
     * Extracts the clearest available validation message from a Spring validation exception.
     *
     * @param exception validation exception raised during request processing
     * @return single user-facing validation message
     */
    private String extractValidationMessage(Exception exception) {
        if (exception instanceof MethodArgumentNotValidException methodArgumentNotValidException) {
            FieldError fieldError = methodArgumentNotValidException.getBindingResult().getFieldError();
            if (fieldError != null && fieldError.getDefaultMessage() != null) {
                return fieldError.getDefaultMessage();
            }
        }
        if (exception instanceof BindException bindException) {
            FieldError fieldError = bindException.getBindingResult().getFieldError();
            if (fieldError != null && fieldError.getDefaultMessage() != null) {
                return fieldError.getDefaultMessage();
            }
        }
        if (exception instanceof ConstraintViolationException constraintViolationException
                && !constraintViolationException.getConstraintViolations().isEmpty()) {
            return constraintViolationException.getConstraintViolations().iterator().next().getMessage();
        }
        if (exception instanceof MissingServletRequestParameterException missingParameterException) {
            return "The %s parameter is required.".formatted(missingParameterException.getParameterName());
        }
        return exception.getMessage() != null ? exception.getMessage() : "The request is invalid.";
    }
}
