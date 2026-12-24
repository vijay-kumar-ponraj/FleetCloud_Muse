package fleet.releases.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import fleet.common.cli.UsageException;
import fleet.common.json.DataException;
import fleet.releases.domain.FileChange;
import fleet.releases.domain.Wave;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

class ReleaseServiceTest {

    private static final String A = "a".repeat(64);
    private static final String B = "b".repeat(64);
    private static final String STORES = """
            [{"id": "st-1", "company_id": "co-1", "name": "North"}]""";
    private static final String ROBOTS = """
            [{"id": "rb-1", "store_id": "st-1", "serial": "s-1", "time_zone": "UTC", "release": "r-9"},
             {"id": "rb-2", "store_id": "st-1", "serial": "s-2", "time_zone": "UTC", "release": "r-10"}]""";
    private static final String OLD = """
            {"release": "r-9", "files": [{"path": "bin/x", "size": 100, "sha256": "%s"}]}""".formatted(A);
    private static final String NEW = """
            {"release": "r-10", "files": [{"path": "bin/x", "size": 75000000, "sha256": "%s"}]}""".formatted(B);
    private static final Instant NOON = Instant.parse("2026-05-02T12:00:00Z");

    private static final Validator VALIDATOR = Validation.buildDefaultValidatorFactory().getValidator();

    @TempDir
    Path folder;

    private Path releases;

    @BeforeEach
    void writeTheData() throws IOException {
        releases = Files.createDirectories(folder.resolve("data-c/releases"));
        write("data-c/stores.json", STORES);
        write("data-c/robots.json", ROBOTS);
        write("data-c/releases/r-9.json", OLD);
        write("data-c/releases/r-10.json", NEW);
    }

    @Test
    void comparesTwoReleases() {
        assertThat(service().diff("r-9", "r-10")).containsExactly(new FileChange(FileChange.Kind.CHANGE, "bin/x"));
    }

    @Test
    void plansTheHighestNumberedReleaseForTheRobotsThatLackIt() {
        assertThat(service().plan(NOON))
                .containsExactly(new Wave(1, Instant.parse("2026-05-02T22:00:00Z"), List.of("rb-1")));
    }

    @Test
    void ranksAReleaseWithoutANumberBelowTheNumberedOnes() throws IOException {
        write("data-c/releases/base.json", OLD.replace("\"r-9\"", "\"base\""));

        assertThat(service().plan(NOON)).extracting(Wave::robots).containsExactly(List.of("rb-1"));
    }

    @Test
    void estimatesEachDownloadAtTenMegabitsASecond() throws IOException {
        write("data-c/robots.json", ROBOTS.replace("\"r-10\"}", "\"r-9\"}"));

        // 75,000,000 bytes take 60 seconds, and the second robot of the store goes in the next wave.
        assertThat(service().plan(NOON)).extracting(Wave::startsAt).containsExactly(
                Instant.parse("2026-05-02T22:00:00Z"), Instant.parse("2026-05-02T22:01:00Z"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"r-99", "../stores", "", ".hidden"})
    void refusesAReleaseNameThatIsUnknownOrNotAName(String name) {
        assertThatThrownBy(() -> service().diff(name, "r-10")).isInstanceOf(UsageException.class);
    }

    static Stream<Arguments> badData() {
        return Stream.of(
                Arguments.of("data-c/stores.json", "null", "stores.json: the file is empty"),
                Arguments.of("data-c/robots.json", ROBOTS.replace("\"st-1\", \"serial\": \"s-2\"",
                        "\"st-9\", \"serial\": \"s-2\""), "robot rb-2 names unknown store st-9"),
                Arguments.of("data-c/robots.json", ROBOTS.replace("\"rb-2\"", "\"rb-1\""), "duplicate robot id rb-1"),
                Arguments.of("data-c/robots.json", ROBOTS.replace("\"r-9\"", "\"r-1\""),
                        "robot rb-1 has unknown release r-1"),
                Arguments.of("data-c/releases/r-10.json", "null", "r-10.json: the file is empty"),
                Arguments.of("data-c/releases/r-10.json", NEW.replace("\"r-10\"", "\"r-11\""),
                        "r-10.json: holds release r-11"),
                Arguments.of("data-c/releases/r-10.json", NEW.replace(B, "xyz"), "files[0].sha256"),
                Arguments.of("data-c/releases/r-10.json", NEW.replace("75000000", "-1"), "files[0].size"),
                Arguments.of("data-c/releases/r-10.json", NEW.replace("]}",
                        ", {\"path\": \"bin/x\", \"size\": 1, \"sha256\": \"" + A + "\"}]}"),
                        "duplicate file id bin/x"));
    }

    @ParameterizedTest
    @MethodSource("badData")
    void refusesBadDataAndNamesTheProblem(String file, String content, String problem) throws IOException {
        write(file, content);

        assertThatThrownBy(() -> service().plan(NOON))
                .isInstanceOf(DataException.class)
                .hasMessageContaining(problem);
    }

    @Test
    void refusesAFolderWithoutReleases() throws IOException {
        Files.delete(releases.resolve("r-9.json"));
        Files.delete(releases.resolve("r-10.json"));

        assertThatThrownBy(() -> service().plan(NOON))
                .isInstanceOf(DataException.class)
                .hasMessageContaining("no release");
    }

    @Test
    void refusesAMissingReleaseFolder() throws IOException {
        Files.delete(releases.resolve("r-9.json"));
        Files.delete(releases.resolve("r-10.json"));
        Files.delete(releases);

        assertThatThrownBy(() -> service().plan(NOON)).isInstanceOf(DataException.class);
    }

    private ReleaseService service() {
        return new ReleaseService(new ReleaseProperties(folder), VALIDATOR);
    }

    private void write(String file, String content) throws IOException {
        Files.writeString(folder.resolve(file), content);
    }

    @ParameterizedTest
    @ValueSource(strings = {"../x", "/etc/passwd", "a//b"})
    void refusesAFilePathThatLeavesTheReleaseFolder(String path) throws IOException {
        write("data-c/releases/r-10.json", NEW.replace("bin/x", path));

        assertThatThrownBy(() -> service().plan(NOON))
                .isInstanceOf(DataException.class)
                .hasMessageContaining("r-10.json")
                .hasMessageContaining("path");
    }

    @Test
    void refusesAFileTooLargeToCount() throws IOException {
        write("data-c/releases/r-10.json", NEW.replace("75000000", "9223372036854775807"));

        assertThatThrownBy(() -> service().plan(NOON))
                .isInstanceOf(DataException.class)
                .hasMessageContaining("size");
    }

    @Test
    void refusesAReleaseLargerThanTheTotalLimit() throws IOException {
        String file = "{\"path\": \"%s\", \"size\": 8000000000, \"sha256\": \"" + B + "\"}";
        write("data-c/releases/r-10.json", "{\"release\": \"r-10\", \"files\": [%s, %s, %s]}"
                .formatted(file.formatted("a"), file.formatted("b"), file.formatted("c")));

        assertThatThrownBy(() -> service().plan(NOON))
                .isInstanceOf(DataException.class)
                .hasMessageContaining("r-10.json")
                .hasMessageContaining("20 GB");
    }

    @Test
    void refusesAPathLongerThanTheLimit() throws IOException {
        write("data-c/releases/r-10.json", NEW.replace("bin/x", "x".repeat(513)));

        assertThatThrownBy(() -> service().plan(NOON))
                .isInstanceOf(DataException.class)
                .hasMessageContaining("path");
    }

    @Test
    void refusesARobotIdLongerThanTheLimit() throws IOException {
        write("data-c/robots.json", ROBOTS.replace("rb-1", "r".repeat(65)));

        assertThatThrownBy(() -> service().plan(NOON))
                .isInstanceOf(DataException.class)
                .hasMessageContaining("[0].id");
    }

    @Test
    void refusesAReleaseWithoutAFileList() throws IOException {
        write("data-c/releases/r-10.json", "{\"release\": \"r-10\"}");

        assertThatThrownBy(() -> service().plan(NOON))
                .isInstanceOf(DataException.class)
                .hasMessageContaining("files");
    }
}
