package fleet.permissions.service;

import fleet.common.json.CheckedData;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The rules across records of data-a, which annotations cannot express: ids are unique, and a record
 * names only records that exist. An assignment that breaks a rule is not listed here, because the loader
 * skips it.
 */
final class DataReferences {

    private DataReferences() {}

    static List<String> problems(JdbcDataLoader.Org org) {
        Set<String> companies = ids(org.companies(), JdbcDataLoader.CompanyRecord::id);
        Set<String> stores = ids(org.stores(), JdbcDataLoader.StoreRecord::id);
        return Stream.of(
                        CheckedData.duplicates("company", org.companies(), JdbcDataLoader.CompanyRecord::id)
                                .stream(),
                        CheckedData.duplicates("store", org.stores(), JdbcDataLoader.StoreRecord::id)
                                .stream(),
                        CheckedData.duplicates("robot", org.robots(), JdbcDataLoader.RobotRecord::id)
                                .stream(),
                        org.stores().stream()
                                .filter(store -> !companies.contains(store.companyId()))
                                .map(store -> "store " + store.id() + " names unknown company " + store.companyId()),
                        org.robots().stream()
                                .filter(robot -> !stores.contains(robot.storeId()))
                                .map(robot -> "robot " + robot.id() + " names unknown store " + robot.storeId()))
                .flatMap(Function.identity())
                .toList();
    }

    static List<String> problems(JdbcDataLoader.Org org, List<JdbcDataLoader.UserRecord> users) {
        Set<String> companies = ids(org.companies(), JdbcDataLoader.CompanyRecord::id);
        return Stream.concat(
                        CheckedData.duplicates("user", users, JdbcDataLoader.UserRecord::id).stream(),
                        users.stream()
                                .filter(user -> user.companyId() != null && !companies.contains(user.companyId()))
                                .map(user -> "user " + user.id() + " names unknown company " + user.companyId()))
                .toList();
    }

    private static <T> Set<String> ids(List<T> records, Function<T, String> id) {
        return records.stream().map(id).collect(Collectors.toSet());
    }
}
