package fleet.releases.service;

import java.util.Objects;
import fleet.common.logging.FleetCloudLoggerStore;
import fleet.common.domain.Caller;
import fleet.common.domain.ConflictException;
import fleet.common.domain.ForbiddenException;
import fleet.common.domain.NotFoundException;
import fleet.common.domain.PageCursor;
import fleet.releases.Constants;
import fleet.releases.domain.DownloadWindow;
import fleet.releases.domain.PlannedRobot;
import fleet.releases.domain.ReleaseFile;
import fleet.releases.domain.RobotStatus;
import fleet.releases.domain.RolloutPlanner;
import fleet.releases.domain.RolloutStatus;
import fleet.releases.domain.StopRule;
import fleet.releases.domain.Wave;
import fleet.releases.persistence.Candidate;
import fleet.releases.persistence.MemberId;
import fleet.releases.persistence.ReleaseRepository;
import fleet.releases.persistence.RobotRelease;
import fleet.releases.persistence.RobotReleaseRepository;
import fleet.releases.persistence.Rollout;
import fleet.releases.persistence.RolloutMember;
import fleet.releases.persistence.RolloutMemberRepository;
import fleet.releases.persistence.RolloutRepository;
import fleet.releases.persistence.StoredFile;
import fleet.releases.persistence.StoredFileRepository;
import fleet.releases.persistence.WaveCount;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Runs rollouts, for admins only. A robot gets its files only while its store is closed, its wave is the
 * current one and no other robot of its store has its turn. A wave is current once every robot of the
 * waves before it has reported.
 */
@Service
public class RolloutService {

    private final ReleaseRepository releases;
    private final StoredFileRepository files;
    private final RobotReleaseRepository states;
    private final RolloutRepository rollouts;
    private final RolloutMemberRepository members;
    private final EntityManager entityManager;
    private final Caller caller;
    private final Clock clock;
    private final RolloutPlanner planner = new RolloutPlanner();
    private final DownloadWindow window = new DownloadWindow();

    public RolloutService(
            ReleaseRepository releases,
            StoredFileRepository files,
            RobotReleaseRepository states,
            RolloutRepository rollouts,
            RolloutMemberRepository members,
            EntityManager entityManager,
            Caller caller,
            Clock clock) {
        this.releases = releases;
        this.files = files;
        this.states = states;
        this.rollouts = rollouts;
        this.members = members;
        this.entityManager = entityManager;
        this.caller = caller;
        this.clock = clock;
    }

    @Transactional
    public RolloutResponse create(CreateRolloutRequest request) {
        if (!caller.isAdmin()) {
            throw new ForbiddenException(Constants.NOT_ALLOWED);
        }
        if (!releases.existsById(request.releaseId())) {
            throw new NotFoundException(Constants.NO_SUCH_RECORD);
        }
        if (rollouts.existsByStatus(RolloutStatus.RUNNING)) {
            throw new ConflictException(Constants.RolloutService.ALREADY_RUNNING);
        }
        List<Candidate> candidates = states.findWithout(request.releaseId());
        if (candidates.isEmpty()) {
            throw new ConflictException(Constants.RolloutService.NOTHING_TO_DO);
        }
        Rollout rollout = new Rollout(request.releaseId(), request.startAt());
        entityManager.persist(rollout);
        Map<String, Candidate> byRobot =
                candidates.stream().collect(Collectors.toMap(Candidate::robotId, Function.identity()));
        for (Wave wave : planner.plan(planned(request.releaseId(), candidates), request.startAt())) {
            for (String robotId : wave.robots()) {
                entityManager.persist(new RolloutMember(
                        new MemberId(rollout.getId(), robotId), byRobot.get(robotId).companyId(), wave.wave()));
            }
        }
        FleetCloudLoggerStore.ROLLOUT_STARTED.logAfterCommit(Map.of(
                "rollout_id", String.valueOf(rollout.getId()),
                "release_id", request.releaseId(),
                "robots", String.valueOf(candidates.size())));
        return response(rollout);
    }

    @Transactional(readOnly = true)
    public RolloutResponse get(long id) {
        return response(visible(rollouts.findById(id).orElse(null)));
    }

    @Transactional
    public RolloutResponse stop(long id) {
        Rollout rollout = visible(rollouts.findForUpdate(id).orElse(null));
        if (RolloutStatus.COMPLETED == rollout.getStatus()) {
            throw new ConflictException(Constants.RolloutService.ALREADY_COMPLETED);
        }
        if (RolloutStatus.RUNNING == rollout.getStatus()) {
            FleetCloudLoggerStore.ROLLOUT_STOPPED.logAfterCommit(Map.of("rollout_id", String.valueOf(id)));
        }
        rollout.stop();
        return response(rollout);
    }

    @Transactional(readOnly = true)
    public RolloutRobotPage robots(long id, String cursor, int limit) {
        visible(rollouts.findById(id).orElse(null));
        String after = PageCursor.decode(Constants.RolloutService.ROBOT_LIST, cursor);
        // One record more than asked for shows whether another page follows.
        List<RolloutMember> found = members.findPage(id, after == null ? "" : after, Limit.of(limit + 1));
        List<RolloutMember> page = found.stream().limit(limit).toList();
        String next = found.size() > limit
                ? PageCursor.encode(Constants.RolloutService.ROBOT_LIST, page.getLast().getRobotId())
                : null;
        return new RolloutRobotPage(page.stream().map(RolloutService::response).toList(), next);
    }

    /** The files a robot still needs. Every page is refused unless the robot may download right now. */
    @Transactional(readOnly = true)
    public DownloadPage files(long id, String robotId, String cursor, int limit) {
        Rollout rollout = visible(rollouts.findById(id).orElse(null));
        RolloutMember member = member(id, robotId);
        RobotRelease state = states.findById(robotId)
                .orElseThrow(() -> new NotFoundException(Constants.NO_SUCH_RECORD));
        Instant now = clock.instant();
        requireTurn(rollout, member);
        if (now.isBefore(rollout.getStartAt())) {
            throw new ConflictException(Constants.RolloutService.NOT_STARTED + rollout.getStartAt());
        }
        if (!window.isOpen(now, state.getTimeZone())) {
            throw new ConflictException(
                    Constants.RolloutService.STORE_OPEN + window.nextOpen(now, state.getTimeZone()));
        }
        requireStoreTurn(id, member);
        String after = PageCursor.decode(Constants.RolloutService.FILE_LIST, cursor);
        List<StoredFile> found = files.findMissing(
                rollout.getReleaseId(), state.getReleaseId(), after == null ? "" : after, Limit.of(limit + 1));
        List<StoredFile> page = found.stream().limit(limit).toList();
        String next = found.size() > limit
                ? PageCursor.encode(Constants.RolloutService.FILE_LIST, page.getLast().getPath())
                : null;
        return new DownloadPage(
                page.stream()
                        .map(file -> new FileResponse(file.getPath(), file.getSize(), file.getSha256()))
                        .toList(),
                next,
                window.closesAt(now, state.getTimeZone()));
    }

    /** Takes the outcome of one robot. The same report may arrive twice. */
    @Transactional
    public RolloutRobotResponse report(long id, String robotId, ResultRequest result) {
        Rollout rollout = visible(rollouts.findForUpdate(id).orElse(null));
        RolloutMember member = member(id, robotId);
        RobotStatus outcome = result.succeeded() ? RobotStatus.SUCCEEDED : RobotStatus.FAILED;
        if (outcome == member.getStatus()) {
            return response(member);
        }
        if (RobotStatus.PENDING != member.getStatus()) {
            throw new ConflictException(Constants.RolloutService.ALREADY_REPORTED);
        }
        // A stopped rollout still records robots that were already downloading.
        if (RolloutStatus.RUNNING == rollout.getStatus()) {
            requireTurn(rollout, member);
        }
        member.finish(outcome, result.error());
        Map<String, String> report = Map.of(
                "rollout_id", String.valueOf(id),
                "robot_id", robotId,
                "error", Objects.requireNonNullElse(result.error(), ""));
        (result.succeeded() ? FleetCloudLoggerStore.ROBOT_SUCCEEDED : FleetCloudLoggerStore.ROBOT_FAILED)
                .logAfterCommit(report);
        if (result.succeeded()) {
            states.findById(robotId)
                    .ifPresent(state -> state.change(state.getTimeZone(), rollout.getReleaseId()));
        }
        if (RolloutStatus.RUNNING == rollout.getStatus()) {
            settle(rollout, member.getWave());
        }
        return response(member);
    }

    private void settle(Rollout rollout, int wave) {
        List<WaveCount> counts = members.countByWave(rollout.getId());
        long size = counts.stream().filter(count -> wave == count.wave()).mapToLong(WaveCount::robots).sum();
        long failed = count(counts, wave, RobotStatus.FAILED);
        if (StopRule.stops(failed, size)) {
            rollout.stop();
            FleetCloudLoggerStore.ROLLOUT_STOPPED_ON_FAILURES.logAfterCommit(Map.of(
                    "rollout_id", String.valueOf(rollout.getId()),
                    "wave", String.valueOf(wave),
                    "failed", String.valueOf(failed),
                    "wave_size", String.valueOf(size)));
        } else if (counts.stream().noneMatch(count -> RobotStatus.PENDING == count.status())) {
            rollout.complete();
            FleetCloudLoggerStore.ROLLOUT_COMPLETED.logAfterCommit(
                    Map.of("rollout_id", String.valueOf(rollout.getId())));
        }
    }

    private void requireTurn(Rollout rollout, RolloutMember member) {
        if (RolloutStatus.RUNNING != rollout.getStatus()) {
            throw new ConflictException(
                    Constants.RolloutService.NOT_RUNNING + rollout.getStatus().name().toLowerCase(Locale.ROOT));
        }
        if (RobotStatus.PENDING != member.getStatus()) {
            throw new ConflictException(Constants.RolloutService.ALREADY_REPORTED);
        }
        int current = members.firstWaveWith(rollout.getId(), RobotStatus.PENDING).orElse(member.getWave());
        if (member.getWave() > current) {
            throw new ConflictException(Constants.RolloutService.WAIT_FOR_WAVE + current);
        }
    }

    /** The robots of a store share its uplink, so they download one at a time. */
    private void requireStoreTurn(long rolloutId, RolloutMember member) {
        members.firstInStore(rolloutId, member.getWave(), RobotStatus.PENDING, member.getRobotId())
                .filter(first -> !first.equals(member.getRobotId()))
                .ifPresent(first -> {
                    throw new ConflictException(Constants.RolloutService.WAIT_FOR_STORE + first);
                });
    }

    private Rollout visible(Rollout rollout) {
        if (rollout == null || !caller.isAdmin()) {
            throw new NotFoundException(Constants.NO_SUCH_RECORD);
        }
        return rollout;
    }

    private RolloutMember member(long rolloutId, String robotId) {
        return members.findById(new MemberId(rolloutId, robotId))
                .orElseThrow(() -> new NotFoundException(Constants.NO_SUCH_RECORD));
    }

    /** Estimates the download of each robot from the release it holds. */
    private List<PlannedRobot> planned(String target, List<Candidate> candidates) {
        List<ReleaseFile> wanted = releaseFiles(target);
        Map<String, Duration> downloads = candidates.stream()
                .map(Candidate::releaseId)
                .distinct()
                .collect(Collectors.toMap(
                        Function.identity(), held -> DownloadTime.of(releaseFiles(held), wanted)));
        return candidates.stream()
                .map(robot -> new PlannedRobot(
                        robot.robotId(), robot.storeId(), robot.timeZone(), downloads.get(robot.releaseId())))
                .toList();
    }

    private List<ReleaseFile> releaseFiles(String release) {
        return files.findByIdReleaseId(release).stream()
                .map(file -> new ReleaseFile(file.getPath(), file.getSize(), file.getSha256()))
                .toList();
    }

    private RolloutResponse response(Rollout rollout) {
        List<WaveCount> counts = members.countByWave(rollout.getId());
        List<WaveResponse> waves = counts.stream()
                .map(WaveCount::wave)
                .distinct()
                .map(wave -> new WaveResponse(
                        wave,
                        counts.stream().filter(count -> wave == count.wave()).mapToLong(WaveCount::robots).sum(),
                        count(counts, wave, RobotStatus.SUCCEEDED),
                        count(counts, wave, RobotStatus.FAILED)))
                .toList();
        return new RolloutResponse(
                rollout.getId(), rollout.getReleaseId(), rollout.getStatus().name(), rollout.getStartAt(), waves);
    }

    private static long count(List<WaveCount> counts, int wave, RobotStatus status) {
        return counts.stream()
                .filter(count -> wave == count.wave() && status == count.status())
                .mapToLong(WaveCount::robots)
                .sum();
    }

    private static RolloutRobotResponse response(RolloutMember member) {
        return new RolloutRobotResponse(
                member.getRobotId(), member.getWave(), member.getStatus().name(), member.getError());
    }
}
