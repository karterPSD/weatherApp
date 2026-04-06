package org.generations.weatherapp.repository;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.ObjectWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.generations.weatherapp.config.AppProperties;
import org.generations.weatherapp.exception.ExternalServiceException;
import org.generations.weatherapp.model.WeatherResponse;
import org.springframework.stereotype.Repository;

/**
 * Repository responsible for persisting successful weather searches to a local JSON file.
 *
 * <p>In larger systems a repository often talks to a database. In this project
 * the persistence requirement is intentionally simpler: every successful search
 * is appended to a JSON history file on disk. This keeps the application easy
 * to run locally without additional infrastructure.</p>
 *
 * <p>The class still follows the repository role because it isolates storage
 * concerns from the service layer. If the project later moves from JSON files
 * to a database, most changes would stay inside this component.</p>
 */
@Repository
public class WeatherHistoryRepository {

    private static final TypeReference<List<WeatherResponse>> WEATHER_HISTORY_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;
    private final ObjectWriter historyWriter;
    private final Path storagePath;

    /**
     * Creates the repository and resolves the file path used for storage.
     *
     * @param objectMapper Jackson mapper used to read and write JSON content
     * @param appProperties configuration object containing the history file path
     */
    public WeatherHistoryRepository(ObjectMapper objectMapper, AppProperties appProperties) {
        this.objectMapper = objectMapper;
        this.historyWriter = objectMapper.writerWithDefaultPrettyPrinter();
        this.storagePath = Path.of(appProperties.storage().filePath());
    }

    /**
     * Appends one successful weather response to the JSON history file.
     *
     * <p>The method is {@code synchronized} because file writes are not
     * inherently safe when multiple requests happen at the same time. This
     * keyword ensures that only one thread enters the method at once, reducing
     * the risk of writing corrupted JSON.</p>
     *
     * <p>The repository reads the existing file, adds the new entry in memory,
     * and writes the full list back in pretty-printed format. This approach is
     * acceptable for a small local project, although it would not be ideal for
     * very large datasets.</p>
     *
     * @param weatherResponse successful weather response to persist
     */
    public synchronized void save(WeatherResponse weatherResponse) {
        try {
            createParentDirectoriesIfNeeded();

            // Read existing history first so the new entry can be appended.
            List<WeatherResponse> history = Files.exists(storagePath)
                    ? objectMapper.readValue(storagePath.toFile(), WEATHER_HISTORY_TYPE)
                    : new ArrayList<>();

            history.add(weatherResponse);
            // Rewrite the full file in a pretty JSON format for easier inspection.
            historyWriter.writeValue(storagePath.toFile(), history);
        } catch (IOException exception) {
            throw new ExternalServiceException("Unable to persist weather history to JSON.", exception);
        }
    }

    /**
     * Creates the parent directory structure of the storage file when needed.
     *
     * <p>If the configured file path has no parent directory, there is nothing
     * to create and the method returns immediately.</p>
     *
     * @throws IOException when the directory creation fails
     */
    private void createParentDirectoriesIfNeeded() throws IOException {
        Path parentDirectory = storagePath.getParent();
        if (parentDirectory != null) {
            Files.createDirectories(parentDirectory);
        }
    }
}
