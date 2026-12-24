package fleet.permissions.service;

import fleet.common.domain.ResourceRef;
import fleet.permissions.domain.Target;
import java.util.Optional;

/** Finds the facts about a record, within the tenant scope of the current person. */
public interface TargetLookup {

    Optional<Target> find(ResourceRef resource);
}
