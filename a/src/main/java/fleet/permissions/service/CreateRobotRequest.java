package fleet.permissions.service;

import fleet.permissions.Constants;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateRobotRequest(
        @NotBlank @Size(max = Constants.MAX_ID_LENGTH) String id,
        @NotBlank @Size(max = Constants.MAX_ID_LENGTH) String storeId,
        @NotBlank @Size(max = Constants.MAX_ID_LENGTH) String serial) {}
