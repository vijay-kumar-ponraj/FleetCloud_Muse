package fleet.common.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CompanyTest {

    @Test
    void isEqualToACompanyWithTheSameId() {
        Company company = new Company("co-1", "One");

        assertThat(company).isEqualTo(company).isEqualTo(new Company("co-1", "Other"));
        assertThat(company).hasSameHashCodeAs(new Company("co-1", "Other"));
        assertThat(company).isNotEqualTo(new Company("co-2", "One")).isNotEqualTo("co-1");
    }

    @Test
    void takesANewName() {
        Company company = new Company("co-1", "One");

        company.rename("Uno");

        assertThat(company.getName()).isEqualTo("Uno");
    }
}
