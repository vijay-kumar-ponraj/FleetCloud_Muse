package fleet.common.json;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

class StrictJsonTest {

    private final JsonMapper mapper = StrictJson.apply(JsonMapper.builder()).build();

    record Sample(String name, Boolean active, Long size, Instant at) {}

    @ParameterizedTest
    @ValueSource(strings = {
        "{\"name\": 5}",
        "{\"name\": 5.5}",
        "{\"name\": true}",
        "{\"active\": 0}",
        "{\"active\": 7}",
        "{\"active\": \"false\"}",
        "{\"size\": 1.9}",
        "{\"size\": \"7\"}",
        "{\"size\": true}",
        "{\"at\": 5}",
        "{\"at\": \"yesterday\"}",
        "{\"name\": \"a\", \"name\": \"b\"}",
    })
    void refusesAValueThatItWouldHaveToGuess(String json) {
        assertThatThrownBy(() -> mapper.readValue(json, Sample.class)).isInstanceOf(JacksonException.class);
    }

    @Test
    void readsValuesOfTheRightType() {
        Sample sample = mapper.readValue(
                "{\"name\": \"a\", \"active\": false, \"size\": 7, \"at\": \"1970-01-01T00:00:00Z\"}",
                Sample.class);

        assertThat(sample).isEqualTo(new Sample("a", false, 7L, Instant.EPOCH));
    }
}
