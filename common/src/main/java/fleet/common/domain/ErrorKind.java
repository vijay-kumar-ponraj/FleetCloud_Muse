package fleet.common.domain;

/** What went wrong, without a tie to HTTP or the command line. Each side decides how to report it. */
public enum ErrorKind {
    INVALID_REQUEST,
    NOT_FOUND,
    FORBIDDEN,
    CONFLICT,
    /** A failure on our side. Its message is logged and never shown to a client. */
    INTERNAL
}
