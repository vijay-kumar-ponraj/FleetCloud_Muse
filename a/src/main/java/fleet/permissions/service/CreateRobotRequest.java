package fleet.permissions.service;

import jakarta.validation.constraints.Pattern;
import fleet.permissions.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateRobotRequest(
        @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) @Pattern(regexp = fleet.common.Constants.ID_PATTERN) String id,
        @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) @Pattern(regexp = fleet.common.Constants.ID_PATTERN) String storeId,
        @NotBlank @Size(max = fleet.common.Constants.MAX_ID_LENGTH) @Pattern(regexp = fleet.common.Constants.LINE_PATTERN) String serial) {}
