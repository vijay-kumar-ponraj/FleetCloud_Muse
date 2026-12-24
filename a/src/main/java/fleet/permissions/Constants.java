package fleet.permissions;

import java.time.Duration;

/**
 * The constants of the permissions module. A constant that one class owns sits in the nested class of
 * the same name, and a constant that several classes share sits at the top level.
 */
public final class Constants {

    public static final String API_V1 = "/api/v1";
    public static final int DEFAULT_PAGE_SIZE = 50;
    public static final int MAX_PAGE_SIZE = 200;
    public static final int MAX_ID_LENGTH = 64;
    public static final int MAX_NAME_LENGTH = 200;
    public static final String NO_SUCH_RECORD = "No such record";
    public static final String NOT_ALLOWED = "You may not change this record";
    public static final String ROLE_PATTERN = "admin|account_manager|company_admin|company_user";

    private Constants() {}

    public static final class PrincipalService {

        public static final Duration CACHE_TIME = Duration.ofSeconds(30);
        public static final int CACHE_SIZE = 25_000;

        private PrincipalService() {}
    }
}
