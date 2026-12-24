package fleet.common.domain;

/** What a task module may ask about the person the current work is done for. */
public interface Caller {

    boolean isAdmin();
}
