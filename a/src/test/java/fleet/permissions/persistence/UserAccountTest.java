package fleet.permissions.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import fleet.permissions.domain.Role;
import java.util.List;
import org.junit.jupiter.api.Test;

class UserAccountTest {

    private static final AssignedStore STORE = new AssignedStore("co-1", "st-1");

    @Test
    void replacesItsAssignments() {
        UserAccount user = new UserAccount("u-1", Role.ACCOUNT_MANAGER, null, true);

        user.assignManaged(List.of("co-1"), List.of(STORE));
        user.assignManaged(List.of("co-2"), List.of());
        user.assignStores(List.of(STORE));

        assertThat(user.getManagedCompanyIds()).containsExactly("co-2");
        assertThat(user.getManagedStores()).isEmpty();
        assertThat(user.getStores()).containsExactly(STORE);
    }

    @Test
    void isEqualToAUserWithTheSameId() {
        UserAccount user = new UserAccount("u-1", Role.ADMIN, null, true);
        UserAccount same = new UserAccount("u-1", Role.COMPANY_USER, "co-1", false);

        assertThat(user).isEqualTo(user).isEqualTo(same).hasSameHashCodeAs(same);
        assertThat(user).isNotEqualTo(new UserAccount("u-2", Role.ADMIN, null, true)).isNotEqualTo("u-1");
    }
}
