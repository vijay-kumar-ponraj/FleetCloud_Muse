package fleet.common.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class StoreTest {

    private final Company company = new Company("co-1", "One");

    @Test
    void takesTheCompanyIdAndANewName() {
        Store store = new Store("st-1", company, "North");

        store.rename("South");

        assertThat(store.getCompany()).isEqualTo(company);
        assertThat(store.getCompanyId()).isEqualTo("co-1");
        assertThat(store.getName()).isEqualTo("South");
    }

    @Test
    void isEqualToAStoreWithTheSameId() {
        Store store = new Store("st-1", company, "North");

        assertThat(store).isEqualTo(store).isEqualTo(new Store("st-1", company, "Other"));
        assertThat(store).hasSameHashCodeAs(new Store("st-1", company, "Other"));
        assertThat(store).isNotEqualTo(new Store("st-2", company, "North")).isNotEqualTo("st-1");
    }
}
