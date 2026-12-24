package fleet.releases.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RolloutMemberTest {

    @Test
    void isEqualToOneWithTheSameId() {
        RolloutMember first = new RolloutMember(new MemberId(1, "rb-1"), "co-1", 1);

        assertThat(first).isEqualTo(first).isEqualTo(new RolloutMember(new MemberId(1, "rb-1"), "co-1", 2));
        assertThat(first).hasSameHashCodeAs(new RolloutMember(new MemberId(1, "rb-1"), "co-1", 2));
        assertThat(first).isNotEqualTo(new RolloutMember(new MemberId(2, "rb-1"), "co-1", 1)).isNotEqualTo("other");
    }
}
