package fleet.common.json;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import java.util.List;
import org.junit.jupiter.api.Test;

class CheckedDataTest {

    record Named(@NotBlank String id) {}

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    @Test
    void namesEachInvalidFieldWithItsPrefix() {
        assertThat(CheckedData.violations(validator, "[1]", new Named(" ")))
                .singleElement()
                .asString()
                .startsWith("[1].id: ");
        assertThat(CheckedData.violations(validator, "", new Named(" ")))
                .singleElement()
                .asString()
                .startsWith("id: ");
    }

    @Test
    void reportsAMissingRecord() {
        assertThat(CheckedData.violations(validator, "[0]", null)).containsExactly("[0]: a record is missing");
    }

    @Test
    void reportsEachRepeatedIdOnce() {
        List<Named> records = List.of(new Named("b"), new Named("a"), new Named("b"), new Named("a"), new Named("c"));

        assertThat(CheckedData.duplicates("thing", records, Named::id))
                .containsExactly("duplicate thing id a", "duplicate thing id b");
    }

    @Test
    void refusesAFileWithProblems() {
        assertThatThrownBy(() -> CheckedData.refuse("x.json", List.of("one", "two")))
                .isInstanceOf(DataException.class)
                .hasMessage("x.json: one; two");
    }

    @Test
    void refusesAnEmptyFile() {
        assertThatThrownBy(() -> CheckedData.present("x.json", null))
                .isInstanceOf(DataException.class)
                .hasMessage("x.json: the file is empty");
        assertThat(CheckedData.present("x.json", "content")).isEqualTo("content");
    }
}
