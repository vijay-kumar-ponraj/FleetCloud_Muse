package fleet.releases.service;

import java.util.Objects;
import fleet.releases.domain.ReleaseSize;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.Max;
import fleet.common.cli.UsageException;
import fleet.common.json.CheckedData;
import fleet.common.json.DataException;
import fleet.common.json.JsonData;
import fleet.releases.Constants;
import fleet.releases.domain.FileChange;
import fleet.releases.domain.PlannedRobot;
import fleet.releases.domain.ReleaseDiff;
import fleet.releases.domain.ReleaseFile;
import fleet.releases.domain.RolloutPlanner;
import fleet.releases.domain.Wave;
import jakarta.validation.Valid;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;

/**
 * Compares releases and plans rollouts from the files in {@code data-c}. The records below are the only
 * place that depends on the layout of those files.
 */
@Service
public class ReleaseService {

    record StoreRecord(@NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id, @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String companyId, @NotBlank @Size(max = fleet.common.Constants.MAX_NAME_LENGTH) String name) {}

    record RobotRecord(
            @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String id,
            @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String storeId,
            @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String serial,
            @NotNull ZoneId timeZone,
            @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String release) {}

    record ReleaseRecord(
            @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) String release,
            @NotNull @Size(max = Constants.MAX_FILES) List<@NotNull @Valid FileRecord> files) {

        @AssertTrue(message = Constants.RELEASE_TOO_LARGE)
        boolean isTotalSizeWithinLimit() {
            return files == null
                    || ReleaseSize.isWithinLimit(files.stream().filter(Objects::nonNull).map(FileRecord::size));
        }
    }

    record FileRecord(
            @NotBlank @Size(max = Constants.MAX_PATH_LENGTH) @Pattern(regexp = Constants.FILE_PATH) String path,
            @NotNull @PositiveOrZero @Max(Constants.MAX_FILE_BYTES) Long size,
            @NotNull @Pattern(regexp = Constants.ReleaseService.SHA256) String sha256) {}

    private final Path folder;
    private final Validator validator;
    private final RolloutPlanner planner = new RolloutPlanner();

    public ReleaseService(ReleaseProperties properties, Validator validator) {
        this.folder = properties.dataFolder().resolve("data-c");
        this.validator = validator;
    }

    public List<FileChange> diff(String before, String after) {
        List<String> names = releaseNames();
        Stream.of(before, after).filter(name -> !names.contains(name)).findFirst().ifPresent(name -> {
            throw new UsageException(Constants.ReleaseService.UNKNOWN_RELEASE + name);
        });
        return ReleaseDiff.between(files(before), files(after));
    }

    /** Plans the highest numbered release for every robot that does not have it yet. */
    public List<Wave> plan(Instant start) {
        List<String> names = releaseNames();
        String target = names.stream()
                .max(Comparator.comparing(ReleaseService::number).thenComparing(Function.identity()))
                .orElseThrow(() -> new DataException(
                        Constants.ReleaseService.RELEASE_FOLDER + ": " + Constants.ReleaseService.NO_RELEASES));
        List<RobotRecord> robots = robots(names);
        List<ReleaseFile> wanted = files(target);
        Map<String, Duration> downloads = robots.stream()
                .map(RobotRecord::release)
                .filter(release -> !target.equals(release))
                .distinct()
                .collect(Collectors.toMap(Function.identity(), release -> DownloadTime.of(files(release), wanted)));
        return planner.plan(
                robots.stream()
                        .filter(robot -> !target.equals(robot.release()))
                        .map(robot -> new PlannedRobot(
                                robot.id(), robot.storeId(), robot.timeZone(), downloads.get(robot.release())))
                        .toList(),
                start);
    }

    private static BigInteger number(String release) {
        Matcher digits = Constants.ReleaseService.TRAILING_NUMBER.matcher(release);
        return digits.find() ? new BigInteger(digits.group()) : BigInteger.ZERO;
    }

    private List<String> releaseNames() {
        Path releases = folder.resolve(Constants.ReleaseService.RELEASE_FOLDER);
        try (Stream<Path> entries = Files.list(releases)) {
            return entries.map(entry -> entry.getFileName().toString())
                    .filter(file -> file.endsWith(Constants.ReleaseService.RELEASE_SUFFIX))
                    .map(file -> file.substring(0, file.length() - Constants.ReleaseService.RELEASE_SUFFIX.length()))
                    .filter(name -> name.matches(Constants.ReleaseService.RELEASE_NAME))
                    .sorted()
                    .toList();
        } catch (IOException e) {
            throw new DataException(fleet.common.Constants.JsonData.CANNOT_READ + releases, e);
        }
    }

    private List<ReleaseFile> files(String name) {
        String file = name + Constants.ReleaseService.RELEASE_SUFFIX;
        ReleaseRecord release = CheckedData.present(
                file,
                new JsonData(folder.resolve(Constants.ReleaseService.RELEASE_FOLDER))
                        .read(file, ReleaseRecord.class));
        CheckedData.refuse(file, CheckedData.violations(validator, "", release));
        CheckedData.refuse(file, Stream.of(release.release())
                .filter(held -> !name.equals(held))
                .map(held -> "holds release " + held)
                .toList());
        CheckedData.refuse(file, CheckedData.duplicates("file", release.files(), FileRecord::path));
        return release.files().stream()
                .map(record -> new ReleaseFile(record.path(), record.size(), record.sha256()))
                .toList();
    }

    private List<RobotRecord> robots(List<String> releases) {
        JsonData data = new JsonData(folder);
        List<StoreRecord> stores = checked(
                Constants.ReleaseService.STORES_FILE,
                data.readList(Constants.ReleaseService.STORES_FILE, StoreRecord.class));
        List<RobotRecord> robots = checked(
                Constants.ReleaseService.ROBOTS_FILE,
                data.readList(Constants.ReleaseService.ROBOTS_FILE, RobotRecord.class));
        var storeIds = stores.stream().map(StoreRecord::id).collect(Collectors.toSet());
        CheckedData.refuse(Constants.ReleaseService.STORES_FILE,
                CheckedData.duplicates("store", stores, StoreRecord::id));
        CheckedData.refuse(Constants.ReleaseService.ROBOTS_FILE, Stream.of(
                        CheckedData.duplicates("robot", robots, RobotRecord::id).stream(),
                        robots.stream()
                                .filter(robot -> !storeIds.contains(robot.storeId()))
                                .map(robot -> "robot " + robot.id() + " names unknown store " + robot.storeId()),
                        robots.stream()
                                .filter(robot -> !releases.contains(robot.release()))
                                .map(robot -> "robot " + robot.id() + " has unknown release " + robot.release()))
                .flatMap(Function.identity())
                .toList());
        return robots;
    }

    private <T> List<T> checked(String file, List<T> records) {
        List<T> present = CheckedData.present(file, records);
        CheckedData.refuse(file, IntStream.range(0, present.size())
                .boxed()
                .flatMap(index ->
                        CheckedData.violations(validator, "[" + index + "]", present.get(index)).stream())
                .toList());
        return present;
    }
}
