package org.generations.weatherapp.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Unit tests for temperature conversions.
 *
 * <p>Small utility methods still deserve tests because they are easy to verify
 * and often reused in multiple places. A simple formula bug could otherwise be
 * repeated everywhere the utility is called.</p>
 */
class TemperatureConverterTest {

    @Test
    void shouldConvertCelsiusToFahrenheit() {
        assertEquals(68.0, TemperatureConverter.toFahrenheit(20.0), 0.001);
    }
}
