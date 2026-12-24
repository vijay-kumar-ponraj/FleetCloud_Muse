package fleet.permissions.domain;

import java.util.Arrays;
import java.util.Locale;

/** The role of a user. Admins and account managers are our staff. */
public enum Role {
    ADMIN,
    ACCOUNT_MANAGER,
    COMPANY_ADMIN,
    COMPANY_USER;

    public boolean isStaff() {
        return this == ADMIN || this == ACCOUNT_MANAGER;
    }

    /** The form used in data files, the database and the API. */
    public String text() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Role fromText(String text) {
        return Arrays.stream(values())
                .filter(role -> role.text().equals(text))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown role: " + text));
    }
}
