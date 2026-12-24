package fleet.releases.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class StoredFileTest {

    @Test
    void isEqualToOneWithTheSameId() {
        StoredFile first = new StoredFile(new ReleaseFileId("r-1", "a"), 1, "x");

        assertThat(first).isEqualTo(first).isEqualTo(new StoredFile(new ReleaseFileId("r-1", "a"), 2, "y"));
        assertThat(first).hasSameHashCodeAs(new StoredFile(new ReleaseFileId("r-1", "a"), 2, "y"));
        assertThat(first).isNotEqualTo(new StoredFile(new ReleaseFileId("r-1", "b"), 1, "x")).isNotEqualTo("other");
    }
}
