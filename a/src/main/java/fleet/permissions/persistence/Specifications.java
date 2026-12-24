package fleet.permissions.persistence;

import fleet.common.persistence.Robot;
import fleet.permissions.domain.StoreScope;
import org.springframework.data.jpa.domain.Specification;

/** Turns a scope into a query condition. */
public final class Specifications {

    private Specifications() {}

    public static Specification<Robot> robots(StoreScope scope) {
        return (root, query, builder) -> scope.all()
                ? builder.conjunction()
                : builder.or(
                        root.get("companyId").in(scope.companyIds()),
                        root.get("store").get("id").in(scope.storeIds()));
    }
}
