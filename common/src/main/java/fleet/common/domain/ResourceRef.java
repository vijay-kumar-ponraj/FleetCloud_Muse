package fleet.common.domain;

import java.util.Objects;

/** Names one record that access is checked for. */
public record ResourceRef(ResourceType type, String id) {

    public ResourceRef {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("id must not be blank");
        }
    }
}
