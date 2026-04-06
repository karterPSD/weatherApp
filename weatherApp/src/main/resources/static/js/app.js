const weatherForm = document.getElementById("weather-form");
const cityInputsContainer = document.getElementById("city-inputs");
const addCityButton = document.getElementById("add-city-button");
const resultPanel = document.getElementById("result-panel");
const resultsGrid = document.getElementById("results-grid");
const errorPopup = document.getElementById("error-popup");
const errorMessage = document.getElementById("error-message");
const closeErrorButton = document.getElementById("close-error-button");
const maximumCities = 5;
let nextInputId = 2;

/**
 * Escapes text before inserting it into HTML templates.
 */
function escapeHtml(value) {
    return String(value)
        .replaceAll("&", "&amp;")
        .replaceAll("<", "&lt;")
        .replaceAll(">", "&gt;")
        .replaceAll("\"", "&quot;")
        .replaceAll("'", "&#39;");
}

/**
 * Returns a compact label based on the weather code.
 */
function getConditionIcon(weatherCode) {
    if (weatherCode === 0) return "Sun";
    if ([1, 2].includes(weatherCode)) return "Clear";
    if ([3, 45, 48].includes(weatherCode)) return "Clouds";
    if ([51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82].includes(weatherCode)) return "Rain";
    if ([71, 73, 75, 77, 85, 86].includes(weatherCode)) return "Snow";
    if ([95, 96, 99].includes(weatherCode)) return "Storm";
    return "Weather";
}

/**
 * Maps the weather code to a visual theme for the result card.
 */
function getWeatherTheme(weatherCode) {
    if (weatherCode === 0 || [1, 2].includes(weatherCode)) return "theme-clear";
    if ([3, 45, 48].includes(weatherCode)) return "theme-cloudy";
    if ([51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82].includes(weatherCode)) return "theme-rain";
    if ([71, 73, 75, 77, 85, 86].includes(weatherCode)) return "theme-snow";
    if ([95, 96, 99].includes(weatherCode)) return "theme-storm";
    return "theme-soft";
}

/**
 * Normalizes a city string so duplicate checks stay consistent.
 */
function normalizeCityKey(city) {
    return city.trim().toLowerCase();
}

/**
 * Returns the current list of non-empty city values.
 */
function getRequestedCities() {
    return Array.from(cityInputsContainer.querySelectorAll("input[name='city']"))
        .map((input) => input.value.trim())
        .filter((city) => city.length > 0);
}

/**
 * Returns the normalized city keys already shown on screen.
 */
function getRenderedCityKeys() {
    return new Set(
        Array.from(resultsGrid.querySelectorAll("[data-city-key]"))
            .map((card) => card.dataset.cityKey)
            .filter(Boolean)
    );
}

/**
 * Creates a removable city input row.
 */
function createCityInputRow(inputId) {
    const row = document.createElement("div");
    row.className = "city-input-row";
    row.dataset.inputId = String(inputId);
    row.innerHTML = `
        <input id="city-${inputId}" name="city" type="text" placeholder="Another city" autocomplete="off">
        <button type="button" class="remove-input-button" aria-label="Remove city input">Remove</button>
    `;
    return row;
}

/**
 * Enables or disables the add button based on the current number of inputs.
 */
function syncAddButtonState() {
    const inputCount = cityInputsContainer.querySelectorAll(".city-input-row").length;
    addCityButton.disabled = inputCount >= maximumCities;
}

/**
 * Returns the upcoming six-day forecast markup for one city.
 */
function renderForecastItems(payload) {
    const nextSixDays = payload.weeklyForecast.slice(1, 7);

    return nextSixDays.map((forecast) => `
        <article class="forecast-item">
            <p class="forecast-date">${escapeHtml(forecast.date)}</p>
            <p class="forecast-label">${escapeHtml(forecast.weatherDescription)}</p>
            <p class="forecast-range">${forecast.temperature.minCelsius.toFixed(0)}° / ${forecast.temperature.maxCelsius.toFixed(0)}°C</p>
        </article>
    `).join("");
}

/**
 * Attaches the shared delete-card behavior to a card element.
 */
function wireCardDeletion(card) {
    card.querySelector(".delete-card-button").addEventListener("click", () => {
        card.remove();
        if (!resultsGrid.children.length) {
            resultPanel.classList.add("hidden");
        }
    });
}

/**
 * Renders one weather result card.
 */
function renderResultCard(payload) {
    const article = document.createElement("article");
    article.className = `weather-card ${getWeatherTheme(payload.details.weatherCode)}`;
    article.dataset.cityKey = normalizeCityKey(payload.cityQuery);
    article.innerHTML = `
        <div class="card-header">
            <div>
                <p class="card-city">${escapeHtml(payload.location.city)}</p>
                <p class="card-country">${escapeHtml(payload.location.country)}</p>
            </div>
            <button type="button" class="delete-card-button" aria-label="Remove weather card">Delete</button>
        </div>
        <div class="current-summary">
            <div>
                <p class="current-temperature">${payload.temperature.celsius.toFixed(1)}°C</p>
                <p class="current-secondary">${payload.temperature.fahrenheit.toFixed(1)}°F</p>
            </div>
            <div class="current-condition">
                <span class="condition-chip">${getConditionIcon(payload.details.weatherCode)}</span>
                <p>${escapeHtml(payload.details.weatherDescription)}</p>
            </div>
        </div>
        <div class="current-details">
            <p>Feels like ${payload.details.apparentTemperatureCelsius.toFixed(1)}°C</p>
            <p>Humidity ${payload.details.relativeHumidity.toFixed(0)}%</p>
            <p>Wind ${payload.details.windSpeedKmh.toFixed(1)} km/h</p>
        </div>
        <section class="forecast-panel">
            <p class="forecast-title">Next 6 days</p>
            <div class="forecast-grid">${renderForecastItems(payload)}</div>
        </section>
    `;

    wireCardDeletion(article);
    resultsGrid.append(article);
    resultPanel.classList.remove("hidden");
}

/**
 * Displays a user-facing error popup.
 */
function renderErrorPopup(message) {
    errorMessage.textContent = message;
    errorPopup.classList.remove("hidden");
}

/**
 * Displays a user-facing form error message.
 */
function renderFormError(message) {
    renderErrorPopup(message);
}

/**
 * Clears only the transient form error state before a new request starts.
 */
function resetTransientState() {
    errorMessage.textContent = "";
    errorPopup.classList.add("hidden");
}

/**
 * Parses a JSON response body without failing the entire UI flow.
 */
async function readJsonSafely(response) {
    try {
        return await response.json();
    } catch (error) {
        return null;
    }
}

/**
 * Returns a fallback message when the backend does not send a JSON error body.
 */
function getFallbackErrorMessage(status) {
    if (status === 404) return "The requested city could not be found.";
    if (status === 429) return "The weather service is receiving too many requests. Please wait a moment and try again.";
    if (status === 502) return "The weather service returned an invalid response. Please try again later.";
    if (status === 503) return "The weather service is currently unreachable. Please try again later.";
    if (status === 504) return "The weather service took too long to respond. Please try again.";
    return "An unexpected error occurred.";
}

addCityButton.addEventListener("click", () => {
    const inputCount = cityInputsContainer.querySelectorAll(".city-input-row").length;
    if (inputCount >= maximumCities) {
        renderFormError("You can search for up to 5 cities at a time.");
        return;
    }

    cityInputsContainer.append(createCityInputRow(nextInputId));
    nextInputId += 1;
    syncAddButtonState();
});

cityInputsContainer.addEventListener("click", (event) => {
    const target = event.target;
    if (!(target instanceof HTMLElement) || !target.classList.contains("remove-input-button")) {
        return;
    }

    target.closest(".city-input-row")?.remove();
    syncAddButtonState();
});

closeErrorButton.addEventListener("click", () => {
    errorPopup.classList.add("hidden");
});

weatherForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    resetTransientState();

    const cities = getRequestedCities();
    if (!cities.length) {
        renderFormError("Please enter at least one city.");
        return;
    }

    const renderedKeys = getRenderedCityKeys();
    const batchKeys = new Set();
    const citiesToFetch = [];
    const duplicates = [];

    for (const city of cities) {
        const cityKey = normalizeCityKey(city);
        if (renderedKeys.has(cityKey) || batchKeys.has(cityKey)) {
            duplicates.push(city);
            continue;
        }

        batchKeys.add(cityKey);
        citiesToFetch.push(city);
    }

    if (!citiesToFetch.length) {
        renderFormError("Those cities are already present in the results.");
        return;
    }

    if (duplicates.length) {
        renderFormError(`Skipped duplicate cities: ${duplicates.join(", ")}.`);
    }

    try {
        await Promise.all(citiesToFetch.map(async (city) => {
            const response = await fetch(`/api/weather?city=${encodeURIComponent(city)}`);
            const payload = await readJsonSafely(response);

            if (!response.ok) {
                renderErrorPopup(`${city}: ${payload?.message || getFallbackErrorMessage(response.status)}`);
                return;
            }

            if (!payload) {
                renderErrorPopup(`${city}: The application returned an invalid response.`);
                return;
            }

            renderResultCard(payload);
        }));
    } catch (error) {
        renderFormError("The local application could not reach the server.");
    }
});

syncAddButtonState();
