package fleet.permissions.persistence;

import fleet.common.persistence.Company;
import fleet.common.persistence.Robot;
import fleet.common.persistence.Store;
import fleet.permissions.domain.CompanyScope;
import fleet.permissions.domain.StoreScope;
import org.springframework.data.jpa.domain.Specification;

/** Turns a scope into a query condition. */
public final class Specifications {

    private Specifications() {}

    public static Specification<Company> companies(CompanyScope scope) {
        return (root, query, builder) ->
                scope.all() ? builder.conjunction() : root.get("id").in(scope.companyIds());
    }

    public static Specification<UserAccount> users(CompanyScope scope) {
        return (root, query, builder) ->
                scope.all() ? builder.conjunction() : root.get("companyId").in(scope.companyIds());
    }

    public static Specification<Store> stores(StoreScope scope) {
        return (root, query, builder) -> scope.all()
                ? builder.conjunction()
                : builder.or(
                        root.get("companyId").in(scope.companyIds()),
                        root.get("id").in(scope.storeIds()));
    }

    public static Specification<Robot> robots(StoreScope scope) {
        return (root, query, builder) -> scope.all()
                ? builder.conjunction()
                : builder.or(
                        root.get("companyId").in(scope.companyIds()),
                        root.get("store").get("id").in(scope.storeIds()));
    }

    /** Records that come after the cursor in id order. All records when there is no cursor. */
    public static <T> Specification<T> after(String cursor) {
        return (root, query, builder) ->
                cursor == null ? builder.conjunction() : builder.greaterThan(root.get("id"), cursor);
    }
}
