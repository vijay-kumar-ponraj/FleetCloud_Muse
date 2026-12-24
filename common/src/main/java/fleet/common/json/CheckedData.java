package fleet.common.json;

import fleet.common.Constants;
import jakarta.validation.Validator;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Checks the content of data files, and names the file and the problem when it refuses one. */
public final class CheckedData {

    private CheckedData() {}

    /** The broken constraints of one record, each starting with the path to the field. */
    public static <T> List<String> violations(Validator validator, String prefix, T record) {
        if (record == null) {
            return List.of(prefix + ": " + Constants.CheckedData.MISSING_RECORD);
        }
        return validator.validate(record).stream()
                .map(violation -> prefix + (prefix.isEmpty() ? "" : ".")
                        + violation.getPropertyPath() + ": " + violation.getMessage())
                .sorted()
                .toList();
    }

    public static <T> List<String> duplicates(String kind, List<T> records, Function<T, String> id) {
        return records.stream()
                .collect(Collectors.groupingBy(id, Collectors.counting()))
                .entrySet()
                .stream()
                .filter(entry -> entry.getValue() > 1)
                .map(entry -> "duplicate " + kind + " id " + entry.getKey())
                .sorted()
                .toList();
    }

    public static <T> T present(String file, T content) {
        if (content == null) {
            throw new DataException(file + ": " + Constants.CheckedData.EMPTY_FILE);
        }
        return content;
    }

    public static void refuse(String file, List<String> problems) {
        if (!problems.isEmpty()) {
            throw new DataException(file + ": " + String.join("; ", problems));
        }
    }
}
