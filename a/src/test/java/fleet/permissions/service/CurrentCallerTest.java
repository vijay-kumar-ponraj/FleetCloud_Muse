package fleet.permissions.service;

import static org.assertj.core.api.Assertions.assertThat;

import fleet.permissions.People;
import org.junit.jupiter.api.Test;

class CurrentCallerTest {

    private final TenantContext context = new TenantContext();
    private final CurrentCaller caller = new CurrentCaller(context);

    @Test
    void isAnAdminOnlyForAnActiveAdmin() {
        assertThat(context.<Boolean, RuntimeException>callAs(People.admin(), caller::isAdmin)).isTrue();
        assertThat(context.<Boolean, RuntimeException>callAs(People.companyAdmin(), caller::isAdmin)).isFalse();
        assertThat(context.<Boolean, RuntimeException>callAs(People.inactiveAdmin(), caller::isAdmin)).isFalse();
    }

    @Test
    void isNotAnAdminWhenNobodyIsBound() {
        assertThat(caller.isAdmin()).isFalse();
    }
}
