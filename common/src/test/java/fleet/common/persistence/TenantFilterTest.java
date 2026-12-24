package fleet.common.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

@DataJpaTest
@ActiveProfiles("test")
@Testcontainers
class TenantFilterTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer POSTGRES =
            new PostgreSQLContainer("postgres:17.12-alpine3.25").withInitScript("test-schema.sql");

    @PersistenceContext
    EntityManager entityManager;

    @BeforeEach
    void twoCompaniesWithOneRobotEach() {
        persist("co-1", "st-1", "rb-1");
        persist("co-2", "st-2", "rb-2");
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void robotBelongsToTheCompanyOfItsStore() {
        Robot robot = entityManager.find(Robot.class, "rb-1");

        assertThat(robot.getCompanyId()).isEqualTo("co-1");
        assertThat(robot.getStore().getId()).isEqualTo("st-1");
        assertThat(robot.getSerial()).isEqualTo("serial-rb-1");
    }

    @Test
    void filterLimitsQueriesToTheAllowedCompanies() {
        TenantFilter.enable(entityManager, Set.of("co-1"));

        assertThat(ids("select c.id from Company c")).containsExactly("co-1");
        assertThat(ids("select s.id from Store s")).containsExactly("st-1");
        assertThat(ids("select r.id from Robot r")).containsExactly("rb-1");
    }

    @Test
    void filterAlsoAppliesToLookupsById() {
        TenantFilter.enable(entityManager, Set.of("co-1"));

        assertThat(entityManager.find(Company.class, "co-2")).isNull();
        assertThat(entityManager.find(Store.class, "st-2")).isNull();
        assertThat(entityManager.find(Robot.class, "rb-2")).isNull();
    }

    @Test
    void callerWithNoCompanySeesNothing() {
        TenantFilter.enable(entityManager, Set.of());

        assertThat(ids("select r.id from Robot r")).isEmpty();
        assertThat(entityManager.find(Robot.class, "rb-1")).isNull();
    }

    @Test
    void companyIdMustNotBeBlank() {
        assertThatThrownBy(() -> new Company("", "no id")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void entitiesWithTheSameIdAreEqual() {
        Robot first = entityManager.find(Robot.class, "rb-1");
        entityManager.clear();
        Robot second = entityManager.find(Robot.class, "rb-1");

        assertThat(second).isNotSameAs(first).isEqualTo(first).hasSameHashCodeAs(first);
    }

    private void persist(String companyId, String storeId, String robotId) {
        Company company = new Company(companyId, "name of " + companyId);
        Store store = new Store(storeId, company, "name of " + storeId);
        entityManager.persist(company);
        entityManager.persist(store);
        entityManager.persist(new Robot(robotId, store, "serial-" + robotId));
    }

    private List<String> ids(String query) {
        return entityManager.createQuery(query, String.class).getResultList();
    }
}
