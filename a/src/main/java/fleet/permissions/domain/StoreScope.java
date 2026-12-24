package fleet.permissions.domain;

import java.util.Set;

/** The stores, and so the robots, that a person can see: whole companies plus single stores. */
public record StoreScope(boolean all, Set<String> companyIds, Set<String> storeIds) {

    public static final StoreScope EVERYTHING = new StoreScope(true, Set.of(), Set.of());
    public static final StoreScope NOTHING = new StoreScope(false, Set.of(), Set.of());

    public StoreScope {
        companyIds = Set.copyOf(companyIds);
        storeIds = Set.copyOf(storeIds);
    }

    public boolean includes(String companyId, String storeId) {
        return all || companyIds.contains(companyId) || storeIds.contains(storeId);
    }
}
