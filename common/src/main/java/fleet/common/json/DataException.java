package fleet.common.json;

import fleet.common.domain.ErrorKind;
import fleet.common.domain.FleetCloudException;

/** A data file is missing or cannot be understood. */
public class DataException extends FleetCloudException {

    public DataException(String message) {
        super(ErrorKind.INTERNAL, message);
    }

    public DataException(String message, Throwable cause) {
        super(ErrorKind.INTERNAL, message, cause);
    }
}
