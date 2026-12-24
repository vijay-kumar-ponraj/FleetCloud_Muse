package fleet.permissions.domain;

import fleet.common.domain.ResourceType;

/**
 * The facts about a record that the rules need. The company id is null for a staff user, and the store
 * id is null for a company or a user.
 */
public record Target(ResourceType type, String companyId, String storeId) {

    public static Target company(String companyId) {
        return new Target(ResourceType.COMPANY, companyId, null);
    }

    public static Target store(String companyId, String storeId) {
        return new Target(ResourceType.STORE, companyId, storeId);
    }

    public static Target robot(String companyId, String storeId) {
        return new Target(ResourceType.ROBOT, companyId, storeId);
    }

    public static Target user(String companyId) {
        return new Target(ResourceType.USER, companyId, null);
    }
}
