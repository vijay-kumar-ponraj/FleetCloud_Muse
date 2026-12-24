package fleet.permissions.service;

import java.util.List;

/** Lists what a person can see. */
public interface VisibilityService {

    /** Sorted ids. Empty for an unknown or inactive user. */
    List<String> visibleRobotIds(String userId);
}
