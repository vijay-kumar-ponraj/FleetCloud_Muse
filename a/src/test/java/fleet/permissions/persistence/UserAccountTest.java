package fleet.permissions.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class UserAccountTest {

    @Test
    void isEqualToAUserWithTheSameId() {
        UserAccount user = new UserAccount("u-1", null);
        UserAccount same = new UserAccount("u-1", "co-1");

        assertThat(user).isEqualTo(user).isEqualTo(same).hasSameHashCodeAs(same);
        assertThat(user).isNotEqualTo(new UserAccount("u-2", null)).isNotEqualTo("u-1");
    }
}
