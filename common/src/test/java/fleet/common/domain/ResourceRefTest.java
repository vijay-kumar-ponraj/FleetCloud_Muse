package fleet.common.domain;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class ResourceRefTest {

    @Test
    void rejectsAMissingType() {
        assertThatThrownBy(() -> new ResourceRef(null, "rb-1")).isInstanceOf(NullPointerException.class);
    }

    @Test
    void rejectsABlankId() {
        assertThatThrownBy(() -> new ResourceRef(ResourceType.ROBOT, " "))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
