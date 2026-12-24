package fleet.permissions.service;

import jakarta.validation.constraints.Pattern;
import fleet.permissions.Constants;
import jakarta.validation.constraints.Size;

/** A field that is absent is left as it is. */
public record UpdateRobotRequest(
        @Size(max = fleet.common.Constants.MAX_ID_LENGTH) @Pattern(regexp = fleet.common.Constants.ID_PATTERN) String storeId,
        @Size(max = fleet.common.Constants.MAX_ID_LENGTH) @Pattern(regexp = fleet.common.Constants.LINE_PATTERN) String serial) {}
