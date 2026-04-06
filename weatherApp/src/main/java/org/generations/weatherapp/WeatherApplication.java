package org.generations.weatherapp;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the application.
 *
 * <p>When a Java program starts, the runtime looks for a {@code main} method.
 * In this project that method is placed in this class, so this is the first
 * application code that runs.</p>
 *
 * <p>The {@link SpringBootApplication} annotation tells Spring Boot to perform
 * the standard startup steps automatically:
 * scan the project for Spring-managed classes, create the application context,
 * configure the embedded web server, and connect controllers, services,
 * configuration classes, and repositories together.</p>
 *
 * <p>Developers who are new to Spring can think of this class as the "on"
 * switch for the whole web application.</p>
 */
@SpringBootApplication
public class WeatherApplication {

    /**
     * Starts the Spring Boot application.
     *
     * <p>Any command-line arguments passed to the Java process are forwarded to
     * Spring Boot. This project does not currently rely on custom arguments,
     * but the parameter is kept because it is the standard Java entry-point
     * signature.</p>
     *
     * @param args optional command-line arguments received at startup
     */
    public static void main(String[] args) {
        SpringApplication.run(WeatherApplication.class, args);
    }
}
