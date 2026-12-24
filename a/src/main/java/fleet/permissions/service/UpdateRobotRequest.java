package fleet.permissions.service;

import fleet.permissions.Constants;
import jakarta.validation.constraints.Size;

/** A field that is absent is left as it is. */
public record UpdateRobotRequest(
        @Size(min = Constants.MIN_ID_LENGTH, max = Constants.MAX_ID_LENGTH) String storeId,
        @Size(min = Constants.MIN_ID_LENGTH, max = Constants.MAX_ID_LENGTH) String serial) {}
