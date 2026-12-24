package fleet.common.json;

import fleet.common.Constants;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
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
    private final JsonMapper mapper = StrictJson.apply(JsonMapper.builder())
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
        List<String> lines;
        try {
            lines = Files.readAllLines(path);
        } catch (IOException e) {
            throw new DataException(Constants.JsonData.CANNOT_READ + path, e);
        }
        return IntStream.range(0, lines.size())
                .filter(index -> !lines.get(index).isBlank())
                .mapToObj(index -> parseLine(path, index + 1, lines.get(index), type))
                .collect(Collectors.toUnmodifiableList());
    }

    private <T> T parseLine(Path path, int number, String line, Class<T> type) {
        try {
            return mapper.readValue(line, type);
        } catch (JacksonException e) {
            throw new DataException(Constants.JsonData.CANNOT_READ + path + " at line " + number, e);
        }
    }

    private <T> T readValue(String file, JavaType type) {
        Path path = folder.resolve(file);
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            return mapper.readValue(reader, type);
        } catch (IOException e) {
            throw new DataException(Constants.JsonData.CANNOT_READ + path, e);
        } catch (JacksonException e) {
            throw new DataException(
                    Constants.JsonData.CANNOT_READ + path + " at line " + e.getLocation().getLineNr(), e);
        }
    }
}
