package fleet.common.json;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class JsonDataTest {

    record Beat(String robotId, int battery) {}

    @TempDir
    Path root;

    @Test
    void readsSnakeCaseFieldsAndIgnoresUnknownOnes() throws IOException {
        write("beat.json", """
                {"robot_id": "rb-1", "battery": 80, "extra": true}
                """);

        assertThat(new JsonData(root).read("beat.json", Beat.class)).isEqualTo(new Beat("rb-1", 80));
    }

    @Test
    void readsAJsonArray() throws IOException {
        write("beats.json", """
                [{"robot_id": "rb-1", "battery": 80}, {"robot_id": "rb-2", "battery": 70}]
                """);

        assertThat(new JsonData(root).readList("beats.json", Beat.class))
                .containsExactly(new Beat("rb-1", 80), new Beat("rb-2", 70));
    }

    @Test
    void readsJsonLinesInFileOrderAndSkipsBlankLines() throws IOException {
        write("beats.jsonl", """
                {"robot_id": "rb-2", "battery": 70}

                {"robot_id": "rb-1", "battery": 80}
                """);

        assertThat(new JsonData(root).readLines("beats.jsonl", Beat.class))
                .containsExactly(new Beat("rb-2", 70), new Beat("rb-1", 80));
    }

    @Test
    void namesTheFileAndLineOfABadRecord() throws IOException {
        write("beats.jsonl", """
                {"robot_id": "rb-1", "battery": 80}
                {"robot_id":
                """);

        assertThatThrownBy(() -> new JsonData(root).readLines("beats.jsonl", Beat.class))
                .isInstanceOf(DataException.class)
                .hasMessageContaining("beats.jsonl")
                .hasMessageContaining("line 2");
    }

    @Test
    void namesAMissingFile() {
        assertThatThrownBy(() -> new JsonData(root).read("absent.json", Beat.class))
                .isInstanceOf(DataException.class)
                .hasMessageContaining("absent.json");
    }

    private void write(String name, String content) throws IOException {
        Files.writeString(root.resolve(name), content);
    }

    @Test
    void namesAMissingLinesFile() {
        assertThatThrownBy(() -> new JsonData(root).readLines("absent.jsonl", Beat.class))
                .isInstanceOf(DataException.class)
                .hasMessageContaining("absent.jsonl");
    }
}
