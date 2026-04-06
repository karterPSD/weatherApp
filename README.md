# Weather App

## Project Overview

Weather App is a small Spring Boot web application that lets a user search for the current weather and seven-day forecast of up to five cities at a time.
The application exposes both a browser interface and a REST endpoint.
When one or more cities are requested, the app:

- resolves the city name into geographic coordinates
- requests the current weather and seven-day forecast from Open-Meteo
- reuses successful searches from the previous hour through an in-memory cache
- returns a structured JSON response
- stores successful searches in a local JSON history file

The project is designed to be easy to read for people who are still learning Java, Maven, and layered backend applications.

## Installation Instructions

### Prerequisites

- Java 17
- Maven 3.9 or later
- an internet connection to reach the Open-Meteo APIs

### Setup Steps

1. Clone or open the project locally.
2. Make sure your terminal or IDE is using Java 17.
3. From the project root, install dependencies and compile the project:

```bash
mvn clean compile
```

4. Start the application:

```bash
mvn spring-boot:run
```

You can also run the main class directly from your IDE:
[WeatherApplication.java](/Users/d00f234/IdeaProjects/weatherApp/src/main/java/org/generations/weatherapp/WeatherApplication.java)

## Usage Guide

After startup, the application is available at `http://localhost:8080`.

### Browser UI

1. Open `http://localhost:8080` in your browser.
2. Type one or more city names such as `Rome`, using the `+` button to add up to five search fields.
3. Submit the form.
4. Read the returned weather cards on the page. The layout is responsive: a single card expands to use the available width, while multiple cards are arranged side by side when space allows.
5. The UI keeps existing cards visible and blocks duplicate city searches until the related card is removed.
6. Remove any card you no longer need with the delete button shown on that card.
7. If a lookup fails, the page shows a dismissible popup error message at the top of the screen instead of creating a failed-result card.

### REST API

You can also call the API directly:

```bash
curl "http://localhost:8080/api/weather?city=Rome"
```

The API returns a JSON payload containing:

- the normalized city query
- resolved city and country
- latitude and longitude
- temperature in Celsius and Fahrenheit
- essential current-weather details: feels-like temperature, humidity, wind speed, and condition code
- a seven-day forecast with daily temperature ranges and condition codes
- the upstream source name
- the timestamp of retrieval

## Example Output

### Example JSON Response

```json
{
  "cityQuery": "Rome",
  "location": {
    "city": "Rome",
    "country": "Italy",
    "coordinates": {
      "latitude": 41.8919,
      "longitude": 12.5113
    }
  },
  "temperature": {
    "celsius": 18.4,
    "fahrenheit": 65.12
  },
  "details": {
    "apparentTemperatureCelsius": 17.8,
    "relativeHumidity": 63.0,
    "windSpeedKmh": 12.4,
    "weatherCode": 1,
    "weatherDescription": "Mainly clear"
  },
  "weeklyForecast": [
    {
      "date": "2026-04-03",
      "temperature": {
        "minCelsius": 12.1,
        "maxCelsius": 20.4,
        "minFahrenheit": 53.78,
        "maxFahrenheit": 68.72
      },
      "weatherCode": 1,
      "weatherDescription": "Mainly clear"
    }
  ],
  "source": "Open-Meteo",
  "retrievedAt": "2026-04-03T00:00:00+02:00"
}
```

### Example Browser Result

The browser page shows one responsive weather card per searched city. Each card includes the resolved location, a compact summary for the current day, a grid of the next 6 upcoming forecast days because the main card already represents today, and a background theme that changes according to the current weather condition.

## Features

- Browser-based user interface served by Spring Boot and Thymeleaf
- Dynamic multi-city search UI with up to five city inputs
- Responsive card layout that expands for one result and arranges multiple cards side by side when space allows
- Duplicate city prevention against already rendered result cards
- REST endpoint at `/api/weather`
- Input validation for city names
- Shared city validation rules reused by both controller and service layers
- Integration with Open-Meteo geocoding and forecast APIs
- One-hour in-memory caching for successful city lookups
- Temperature conversion from Celsius to Fahrenheit
- Leaner weather payload focused on essential values only
- Seven-day forecast mapping with daily temperature ranges
- Human-readable mapping of Open-Meteo weather codes
- Local persistence of successful searches in `data/weather-history.json`
- Centralized JSON error handling for API consumers
- Safer frontend rendering for remote text values
- Dismissible popup errors in the browser UI instead of failed-result cards
- Removable result cards in the browser UI
- Weather-themed card backgrounds based on the current condition
- Unit and web-layer tests for core behavior

## Error Handling

The application handles invalid input and external failures in a consistent way.

- Blank or invalid city names return HTTP `400 Bad Request`
- Unknown cities return HTTP `404 Not Found`
- Provider timeout errors return HTTP `504 Gateway Timeout`
- Provider rate limit errors return HTTP `429 Too Many Requests`
- Network connectivity problems return HTTP `503 Service Unavailable`
- Unexpected provider responses return HTTP `502 Bad Gateway`
- Unexpected internal errors return HTTP `500 Internal Server Error`

All API errors are returned as JSON with a timestamp, status code, error name, and readable message.

Internally, the application also uses a shared validation utility so the same city rules are applied consistently at the HTTP boundary and inside the service layer.

## API Information

This project uses the Open-Meteo public APIs:

- Geocoding API: resolves a city name into latitude and longitude
- Forecast API: returns the current weather values and daily forecast for the resolved coordinates

In the codebase, the external integration is handled by:
[OpenMeteoClient.java](/Users/d00f234/IdeaProjects/weatherApp/src/main/java/org/generations/weatherapp/client/OpenMeteoClient.java)

The application also stores successful searches locally in:
`data/weather-history.json`

## Future Improvements

- Allow users to view previous searches from the UI
- Replace JSON-file history with a database if search volume grows
- Add integration tests against a mock HTTP server
- Improve internationalization for city search and UI labels
- Add Docker support for easier local setup

## Project Structure

- `config`: Spring configuration and typed application properties
- `client`: external HTTP integration with Open-Meteo
- `controller`: MVC and REST entry points
- `dto`: raw payload mapping for external APIs
- `exception`: custom exception types for clear error handling
- `model`: application response models
- `repository`: local JSON persistence logic
- `service`: main business workflow
- `util`: reusable helper classes
