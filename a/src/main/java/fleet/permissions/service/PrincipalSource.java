package fleet.permissions.service;

import fleet.permissions.domain.Principal;
import java.util.Optional;

/** Reads a person from the database, before any tenant scope is known. */
public interface PrincipalSource {

    Optional<Principal> find(String userId);
}
