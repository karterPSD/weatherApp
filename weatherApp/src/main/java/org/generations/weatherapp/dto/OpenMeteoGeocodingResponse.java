package org.generations.weatherapp.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;

/**
 * DTO representing the geocoding JSON returned by Open-Meteo.
 *
 * <p>DTO stands for Data Transfer Object. In this project DTOs are used only
 * for communication with the external API. They intentionally mirror the shape
 * of the provider payload and are kept separate from the application's own
 * response models.</p>
 *
 * <p>This separation is useful because the provider may change its schema in
 * the future. If that happens, only the integration layer should need updates.</p>
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record OpenMeteoGeocodingResponse(List<GeocodingResult> results) {

    /**
     * DTO representing one candidate location returned by the geocoding API.
     *
     * <p>The provider may return multiple matches for a city name. The service
     * currently uses the first available result.</p>
     *
     * @param name location name returned by the provider
     * @param country country associated with the location
     * @param latitude latitude later used for the weather query
     * @param longitude longitude later used for the weather query
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GeocodingResult(
            String name,
            String country,
            Double latitude,
            Double longitude
    ) {
    }
}
