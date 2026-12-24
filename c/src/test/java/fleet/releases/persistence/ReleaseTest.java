package fleet.releases.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ReleaseTest {

    @Test
    void isEqualToOneWithTheSameId() {
        Release first = new Release("r-1", 1);

        assertThat(first).isEqualTo(first).isEqualTo(new Release("r-1", 2));
        assertThat(first).hasSameHashCodeAs(new Release("r-1", 2));
        assertThat(first).isNotEqualTo(new Release("r-2", 1)).isNotEqualTo("other");
    }
}
