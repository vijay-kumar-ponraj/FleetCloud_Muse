package fleet.common.domain;

/**
 * Answers whether a user may act on a resource. The permissions module implements it, so that other
 * task modules do not depend on that module.
 */
public interface AccessCheck {

    /** Returns false for an unknown user, an inactive user or an unknown resource. */
    boolean isAllowed(String userId, Action action, ResourceRef resource);
}
