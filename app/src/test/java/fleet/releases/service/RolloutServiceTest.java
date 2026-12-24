package fleet.releases.service;

import fleet.common.logging.CapturedLogs;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;
import static org.mockito.Mockito.when;

import fleet.app.DatabaseTest;
import fleet.common.domain.ConflictException;
import fleet.common.domain.ForbiddenException;
import fleet.common.domain.InvalidRequestException;
import fleet.common.domain.NotFoundException;
import fleet.permissions.service.PrincipalService;
import fleet.permissions.service.TenantContext;
import jakarta.persistence.EntityManagerFactory;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

class RolloutServiceTest extends DatabaseTest {

    private static final Instant START = Instant.parse("2030-05-02T12:00:00Z");
    private static final Instant NIGHT = Instant.parse("2030-05-02T22:00:00Z");
    private static final String A = "a".repeat(64);
    private static final String B = "b".repeat(64);
    private static final String C = "c".repeat(64);
    private static final String D = "d".repeat(64);

    @Autowired
    RolloutService rollouts;

    @Autowired
    ReleaseRegistry registry;

    @Autowired
    PrincipalService principals;

    @Autowired
    TenantContext context;

    @Autowired
    EntityManagerFactory factory;

    @MockitoBean
    Clock clock;

    @Value("${fleet.owner-datasource.url}")
    String url;

    private JdbcTemplate owner;

    @BeforeEach
    void registerTwoReleasesAndThreeRobots() {
        owner = new JdbcTemplate(new DriverManagerDataSource(url, "postgres", ""));
        owner.execute("TRUNCATE releases, rollouts CASCADE");
        at(START);
        asAdmin(() -> {
            registry.create(release("r-1", file("a", A), file("b", B)));
            registry.create(release("r-2", file("a", A), file("b", C), file("c", D), file("copy", A)));
            register("rb-1", "UTC", "r-1");
            register("rb-2", "Asia/Tokyo", "r-1");
            return register("rb-3", "UTC", "r-1");
        });
    }

    @Test
    void putsTheRobotsInWaves() {
        RolloutResponse rollout = start();

        assertThat(rollout.status()).isEqualTo("RUNNING");
        assertThat(rollout.waves()).containsExactly(
                new WaveResponse(1, 1, 0, 0), new WaveResponse(2, 1, 0, 0), new WaveResponse(3, 1, 0, 0));
        assertThat(robots(rollout.id(), null, 50).items())
                .extracting(RolloutRobotResponse::robotId, RolloutRobotResponse::wave)
                .containsExactly(tuple("rb-1", 1), tuple("rb-2", 2), tuple("rb-3", 3));
    }

    @Test
    void refusesADownloadWhileTheStoreIsOpen() {
        long id = start().id();
        at(Instant.parse("2030-05-02T21:59:59Z"));

        assertThatThrownBy(() -> files(id, "rb-1"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("store is open")
                .hasMessageContaining("2030-05-02T22:00:00Z");
    }

    @Test
    void listsOnlyTheContentTheRobotLacksWhileTheStoreIsClosed() {
        long id = start().id();
        at(NIGHT);

        DownloadPage page = files(id, "rb-1");

        assertThat(page.items()).extracting(FileResponse::path).containsExactly("b", "c");
        assertThat(page.closesAt()).isEqualTo(Instant.parse("2030-05-03T07:00:00Z"));
        assertThat(page.nextCursor()).isNull();
    }

    @Test
    void checksTheWindowAgainForEveryPage() {
        long id = start().id();
        at(Instant.parse("2030-05-03T06:59:59Z"));
        DownloadPage first = asAdmin(() -> rollouts.files(id, "rb-1", null, 1));
        at(Instant.parse("2030-05-03T07:00:00Z"));

        assertThat(first.items()).extracting(FileResponse::path).containsExactly("b");
        assertThatThrownBy(() -> asAdmin(() -> rollouts.files(id, "rb-1", first.nextCursor(), 1)))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void refusesADownloadBeforeTheStartTime() {
        long id = asAdmin(() -> rollouts.create(new CreateRolloutRequest("r-2", NIGHT.plusSeconds(3600))))
                .id();
        at(NIGHT);

        assertThatThrownBy(() -> files(id, "rb-1"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("not started");
    }

    @Test
    void holdsALaterWaveUntilTheEarlierOneHasReported() {
        long id = start().id();
        // 13:00 UTC is 22:00 in Tokyo, so only the wave stands in the way.
        at(Instant.parse("2030-05-02T13:00:00Z"));

        assertThatThrownBy(() -> files(id, "rb-2"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("wave 1");
        assertThatThrownBy(() -> report(id, "rb-2", true)).isInstanceOf(ConflictException.class);

        report(id, "rb-1", true);

        assertThat(files(id, "rb-2").items()).hasSize(2);
    }

    @Test
    void completesWhenEveryRobotHasReportedAndRemembersTheNewRelease() {
        long id = start().id();

        report(id, "rb-1", true);
        report(id, "rb-2", true);
        report(id, "rb-3", false);

        assertThat(get(id).status()).isEqualTo("COMPLETED");
        assertThat(owner.queryForList("SELECT release_id FROM robot_releases ORDER BY robot_id", String.class))
                .containsExactly("r-2", "r-2", "r-1");
    }

    @Test
    void stopsWhenTwoRobotsOfAWaveFail() {
        addRobots(3);
        long id = start().id();
        List<String> second = inWave(id, 2);
        report(id, inWave(id, 1).getFirst(), false);
        assertThat(get(id).status()).isEqualTo("RUNNING");

        report(id, second.get(0), false);
        report(id, second.get(1), false);

        assertThat(get(id).status()).isEqualTo("STOPPED");
        at(NIGHT);
        String waiting = inWave(id, 3).getFirst();
        assertThatThrownBy(() -> files(id, waiting))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("stopped");
    }

    @Test
    void takesTheSameReportTwiceButNotADifferentOne() {
        long id = start().id();

        report(id, "rb-1", true);

        assertThat(report(id, "rb-1", true).status()).isEqualTo("SUCCEEDED");
        assertThatThrownBy(() -> report(id, "rb-1", false)).isInstanceOf(ConflictException.class);
    }

    @Test
    void canBeStoppedMoreThanOnceButNotAfterItCompletes() {
        long first = start().id();

        assertThat(asAdmin(() -> rollouts.stop(first)).status()).isEqualTo("STOPPED");
        assertThat(asAdmin(() -> rollouts.stop(first)).status()).isEqualTo("STOPPED");

        long second = start().id();
        report(second, "rb-1", true);
        report(second, "rb-2", true);
        report(second, "rb-3", true);
        assertThatThrownBy(() -> asAdmin(() -> rollouts.stop(second))).isInstanceOf(ConflictException.class);
    }

    @Test
    void allowsOneRunningRolloutAtATime() {
        start();

        assertThatThrownBy(this::start).isInstanceOf(ConflictException.class);
    }

    @Test
    void refusesARolloutThatNoRobotNeeds() {
        asAdmin(() -> registry.create(release("r-3", file("a", A))));
        owner.update("UPDATE robot_releases SET release_id = 'r-3'");

        assertThatThrownBy(() -> asAdmin(() -> rollouts.create(new CreateRolloutRequest("r-3", START))))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void changesWhatARobotIsRegisteredWith() {
        asAdmin(() -> register("rb-1", "Europe/Berlin", "r-2"));

        assertThat(owner.queryForMap("SELECT time_zone, release_id FROM robot_releases WHERE robot_id = 'rb-1'"))
                .containsEntry("time_zone", "Europe/Berlin")
                .containsEntry("release_id", "r-2");
    }

    @Test
    void reportsUnknownRecordsAsMissing() {
        long id = start().id();

        assertThatThrownBy(() -> asAdmin(() -> registry.get("r-9"))).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> asAdmin(() -> register("rb-9", "UTC", "r-1")))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> asAdmin(() -> register("rb-1", "UTC", "r-9")))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> asAdmin(() -> rollouts.create(new CreateRolloutRequest("r-9", START))))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> get(id + 1000)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> files(id, "rb-9")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void refusesARepeatedReleaseIdOrPath() {
        assertThatThrownBy(() -> asAdmin(() -> registry.create(release("r-1", file("a", A)))))
                .isInstanceOf(ConflictException.class);
        assertThatThrownBy(() -> asAdmin(() -> registry.create(release("r-4", file("a", A), file("a", B)))))
                .isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void storesAReleaseLargerThanOneBatch() {
        FileRequest[] files = IntStream.range(0, 250)
                .mapToObj(number -> file("f" + (1000 + number), A))
                .toArray(FileRequest[]::new);

        asAdmin(() -> registry.create(release("big", files)));

        assertThat(asAdmin(() -> registry.get("big")).fileCount()).isEqualTo(250);
    }

    @Test
    void isHiddenFromEveryoneButAnAdmin() {
        long id = start().id();

        assertThatThrownBy(() -> as("u-ca", () -> rollouts.get(id))).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> as("u-ca", () -> rollouts.files(id, "rb-1", null, 50)))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> as("u-ca", () -> registry.get("r-1"))).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> as("u-ca", () -> registry.create(release("r-9", file("a", A)))))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> as("u-ca", () -> rollouts.create(new CreateRolloutRequest("r-2", START))))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void walksEveryRobotOnceAndReadsEachPageWithAFixedNumberOfQueries() {
        addRobots(20);
        long id = start().id();
        RolloutRobotPage first = robots(id, null, 10);
        Statistics statistics = factory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        RolloutRobotPage second = robots(id, first.nextCursor(), 10);

        // The allowed companies, the rollout and the page.
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(3);
        RolloutRobotPage third = robots(id, second.nextCursor(), 10);
        assertThat(Stream.of(first, second, third).flatMap(page -> page.items().stream()))
                .extracting(RolloutRobotResponse::robotId)
                .hasSize(23)
                .doesNotHaveDuplicates();
        assertThat(third.nextCursor()).isNull();
    }

    @Test
    void continuesAFileListAfterItsCursor() {
        long id = start().id();
        at(NIGHT);
        DownloadPage first = asAdmin(() -> rollouts.files(id, "rb-1", null, 1));

        DownloadPage second = asAdmin(() -> rollouts.files(id, "rb-1", first.nextCursor(), 1));

        assertThat(second.items()).extracting(FileResponse::path).containsExactly("c");
        assertThat(second.nextCursor()).isNull();
    }

    @Test
    void stillRecordsAResultAfterTheRolloutStopped() {
        long id = start().id();
        asAdmin(() -> rollouts.stop(id));

        assertThat(report(id, "rb-1", true).status()).isEqualTo("SUCCEEDED");
        assertThat(get(id).status()).isEqualTo("STOPPED");
    }

    @Test
    void refusesADownloadToARobotThatHasReported() {
        long id = start().id();
        report(id, "rb-1", true);
        at(NIGHT);

        assertThatThrownBy(() -> files(id, "rb-1"))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining("already reported");
    }

    @Test
    void doesNotLetAnyoneButAnAdminRegisterARobot() {
        assertThatThrownBy(() -> as("u-ca", () -> register("rb-1", "UTC", "r-1")))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void readsAPageOfFilesWithAFixedNumberOfQueries() {
        long id = start().id();
        at(NIGHT);
        Statistics statistics = factory.unwrap(SessionFactory.class).getStatistics();
        statistics.clear();

        assertThat(files(id, "rb-1").items()).hasSize(2);

        // The allowed companies, the rollout, the robot, its release, the current wave, the store queue
        // and the page.
        assertThat(statistics.getPrepareStatementCount()).isEqualTo(7);
    }

    @Test
    void letsOneRobotOfAStoreDownloadAtATime() {
        // Leaves rb-1 and three more, all in one store, so the waves hold one, one and two robots.
        owner.update("DELETE FROM robot_releases WHERE robot_id <> 'rb-1'");
        addRobots(3);
        long id = start().id();
        report(id, inWave(id, 1).getFirst(), true);
        report(id, inWave(id, 2).getFirst(), true);
        String first = inWave(id, 3).get(0);
        String second = inWave(id, 3).get(1);
        at(NIGHT);

        assertThat(files(id, first).items()).hasSize(2);
        assertThatThrownBy(() -> files(id, second))
                .isInstanceOf(ConflictException.class)
                .hasMessageContaining(first);

        report(id, first, false);

        assertThat(files(id, second).items()).hasSize(2);
    }

    @Test
    void rejectsACursorFromAnotherList() {
        long id = start().id();

        assertThatThrownBy(() -> robots(id, "nonsense", 10)).isInstanceOf(InvalidRequestException.class);
    }

    private RolloutResponse start() {
        return asAdmin(() -> rollouts.create(new CreateRolloutRequest("r-2", START)));
    }

    private RolloutResponse get(long id) {
        return asAdmin(() -> rollouts.get(id));
    }

    private RolloutRobotPage robots(long id, String cursor, int limit) {
        return asAdmin(() -> rollouts.robots(id, cursor, limit));
    }

    private DownloadPage files(long id, String robot) {
        return asAdmin(() -> rollouts.files(id, robot, null, 50));
    }

    private RolloutRobotResponse report(long id, String robot, boolean succeeded) {
        ResultRequest result = new ResultRequest(succeeded, succeeded ? null : "bad hash");
        return asAdmin(() -> rollouts.report(id, robot, result));
    }

    private List<String> inWave(long id, int wave) {
        return robots(id, null, 200).items().stream()
                .filter(robot -> robot.wave() == wave)
                .map(RolloutRobotResponse::robotId)
                .toList();
    }

    private Void register(String robot, String zone, String release) {
        registry.setReleaseState(robot, new ReleaseStateRequest(ZoneId.of(zone), release));
        return null;
    }

    private void addRobots(int count) {
        IntStream.range(0, count).forEach(number -> {
            String robot = "rb-x" + (100 + number);
            owner.update("INSERT INTO robots (id, store_id, company_id, serial) VALUES (?, 'st-1', 'co-1', 'x')", robot);
            asAdmin(() -> register(robot, "UTC", "r-1"));
        });
    }

    private void at(Instant now) {
        when(clock.instant()).thenReturn(now);
    }

    private <T> T asAdmin(Supplier<T> work) {
        return as("u-admin", work);
    }

    private <T> T as(String user, Supplier<T> work) {
        return context.callAs(principals.find(user).orElseThrow(), work::get);
    }

    private static CreateReleaseRequest release(String id, FileRequest... files) {
        return new CreateReleaseRequest(id, List.of(files));
    }

    private static FileRequest file(String path, String hash) {
        return new FileRequest(path, 10L, hash);
    }

    @Test
    void logsTheStartAndTheStopOnFailures() {
        addRobots(3);
        try (CapturedLogs logs = new CapturedLogs()) {
            long id = start().id();
            report(id, inWave(id, 1).getFirst(), true);
            inWave(id, 2).forEach(robot -> report(id, robot, false));

            assertThat(logs.lines())
                    .anyMatch(line -> line.startsWith("INFO [ROLLOUT.STARTED]"))
                    .anyMatch(line -> line.startsWith("WARN [ROBOT.FAILED]"))
                    .anyMatch(line -> line.startsWith("WARN [ROLLOUT.STOPPED_ON_FAILURES]")
                            && line.contains("failed=\"2\"") && line.contains("wave=\"2\""));
        }
    }

    @Test
    void logsAnOperatorStopAndACompletion() {
        try (CapturedLogs logs = new CapturedLogs()) {
            long first = start().id();
            asAdmin(() -> rollouts.stop(first));
            long second = start().id();
            report(second, "rb-1", true);
            report(second, "rb-2", true);
            report(second, "rb-3", true);

            assertThat(logs.lines())
                    .anyMatch(line -> line.startsWith("INFO [ROLLOUT.STOPPED]"))
                    .anyMatch(line -> line.startsWith("INFO [ROLLOUT.COMPLETED]"));
        }
    }
}
