package fleet.common.logging;

import java.util.Map;
import org.slf4j.event.Level;

/** Every log line of the application. A prefix names the area and the event, and never changes. */
public enum FleetCloudLoggerStore {
    HTTP_REQUEST("HTTP.REQUEST", Level.INFO, "Request handled"),
    AUTH_REJECTED("AUTH.UNAUTHORIZED", Level.WARN, "A request had no valid login"),
    ACCESS_DENIED("ACCESS.FORBIDDEN", Level.WARN, "A request was not allowed"),
    TOKEN_ISSUED("AUTH.TOKEN_ISSUED", Level.INFO, "A local token was issued"),
    REQUEST_REJECTED("REQUEST.REJECTED", Level.INFO, "The request was rejected"),
    REQUEST_INVALID("REQUEST.INVALID", Level.INFO, "Some fields were not valid"),
    REQUEST_CONFLICT("REQUEST.CONFLICT", Level.INFO, "The change conflicted with the data"),
    REQUEST_FAILED("REQUEST.FAILED", Level.ERROR, "The request failed"),
    COMPANY_CREATED("COMPANY.CREATED", Level.INFO, "Company created"),
    COMPANY_RENAMED("COMPANY.RENAMED", Level.INFO, "Company renamed"),
    STORE_CREATED("STORE.CREATED", Level.INFO, "Store created"),
    STORE_RENAMED("STORE.RENAMED", Level.INFO, "Store renamed"),
    STORE_DELETED("STORE.DELETED", Level.INFO, "Store deleted"),
    ROBOT_CREATED("ROBOT.CREATED", Level.INFO, "Robot created"),
    ROBOT_UPDATED("ROBOT.UPDATED", Level.INFO, "Robot updated"),
    ROBOT_DELETED("ROBOT.DELETED", Level.INFO, "Robot deleted"),
    USER_CREATED("USER.CREATED", Level.INFO, "User created"),
    USER_UPDATED("USER.UPDATED", Level.INFO, "User updated"),
    USER_ASSIGNED("USER.ASSIGNED", Level.INFO, "User assignments replaced"),
    DATA_LOADED("DATA.LOADED", Level.INFO, "The data files were loaded"),
    DATA_ASSIGNMENT_SKIPPED("DATA.ASSIGNMENT_SKIPPED", Level.WARN, "An assignment that breaks a rule was skipped"),
    RELEASE_CREATED("RELEASE.CREATED", Level.INFO, "Release recorded"),
    RELEASE_STATE_SET("ROBOT.RELEASE_STATE", Level.INFO, "The release of a robot was recorded"),
    ROBOT_SUCCEEDED("ROBOT.SUCCEEDED", Level.INFO, "A robot reported success"),
    ROBOT_FAILED("ROBOT.FAILED", Level.WARN, "A robot reported a failure"),
    ROLLOUT_STARTED("ROLLOUT.STARTED", Level.INFO, "Rollout started"),
    ROLLOUT_STOPPED("ROLLOUT.STOPPED", Level.INFO, "The rollout was stopped by a person"),
    ROLLOUT_STOPPED_ON_FAILURES("ROLLOUT.STOPPED_ON_FAILURES", Level.WARN, "The rollout stopped because too many robots failed"),
    ROLLOUT_COMPLETED("ROLLOUT.COMPLETED", Level.INFO, "Rollout completed"),
    COMMAND_RUN("COMMAND.RUN", Level.INFO, "Command finished"),
    COMMAND_UNKNOWN("COMMAND.UNKNOWN", Level.WARN, "Unknown command"),
    COMMAND_REJECTED("COMMAND.REJECTED", Level.WARN, "The arguments of a command were rejected"),
    COMMAND_DATA_REFUSED("COMMAND.DATA_REFUSED", Level.WARN, "A command refused the data"),
    COMMAND_FAILED("COMMAND.FAILED", Level.ERROR, "A command failed");

    private final String prefix;
    private final Level level;
    private final String message;

    FleetCloudLoggerStore(String prefix, Level level, String message) {
        this.prefix = prefix;
        this.level = level;
        this.message = message;
    }

    public String prefix() {
        return prefix;
    }

    public void log(Map<String, String> paramMap) {
        with(paramMap).write();
    }

    public void log(Map<String, String> paramMap, Throwable cause) {
        with(paramMap).write(cause);
    }

    public void logAfterCommit(Map<String, String> paramMap) {
        with(paramMap).writeAfterCommit();
    }

    private FleetCloudLogger with(Map<String, String> paramMap) {
        return new FleetCloudLogger(prefix, level, message, paramMap);
    }
}
