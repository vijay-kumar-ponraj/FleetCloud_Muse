package fleet.common.json;

import fleet.common.Constants;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.PropertyNamingStrategies;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads the JSON files of one data folder. Field names in the files are in snake case, and fields that
 * the target type does not have are ignored.
 */
public final class JsonData {

    private final Path folder;
    private final JsonMapper mapper = JsonMapper.builder()
            .propertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE)
            .build();

    public JsonData(Path folder) {
        this.folder = Objects.requireNonNull(folder, "folder");
    }

    public <T> T read(String file, Class<T> type) {
        return readValue(file, mapper.constructType(type));
    }

    public <T> List<T> readList(String file, Class<T> elementType) {
        return readValue(file, mapper.getTypeFactory().constructCollectionType(List.class, elementType));
    }

    /** Reads a JSON Lines file, keeping the order of the lines. */
    public <T> List<T> readLines(String file, Class<T> type) {
        Path path = folder.resolve(file);
        List<T> values = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            int number = 0;
            for (String line = reader.readLine(); line != null; line = reader.readLine()) {
                number++;
                if (line.isBlank()) {
                    continue;
                }
                try {
                    values.add(mapper.readValue(line, type));
                } catch (JacksonException e) {
                    throw new DataException(Constants.JsonData.CANNOT_READ + path + " at line " + number, e);
                }
            }
        } catch (IOException e) {
            throw new DataException(Constants.JsonData.CANNOT_READ + path, e);
        }
        return List.copyOf(values);
    }

    private <T> T readValue(String file, JavaType type) {
        Path path = folder.resolve(file);
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            return mapper.readValue(reader, type);
        } catch (IOException | JacksonException e) {
            throw new DataException(Constants.JsonData.CANNOT_READ + path, e);
        }
    }
}
