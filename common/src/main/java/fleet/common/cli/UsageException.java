package fleet.common.cli;

import fleet.common.domain.ErrorKind;
import fleet.common.domain.FleetCloudException;

/** The command line arguments are wrong. The message says what was expected. */
public class UsageException extends FleetCloudException {

    public UsageException(String message) {
        super(ErrorKind.INVALID_REQUEST, message);
    }
}
