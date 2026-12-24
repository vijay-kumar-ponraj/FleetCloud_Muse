package fleet.app;

import static org.assertj.core.api.Assertions.assertThat;

import fleet.permissions.service.PrincipalService;
import fleet.permissions.service.TenantContext;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;

class TenantTransactionManagerTest extends DatabaseTest {

    @Autowired
    TransactionTemplate transactions;

    @Autowired
    TenantContext context;

    @Autowired
    PrincipalService principals;

    @PersistenceContext
    EntityManager entityManager;

    @Test
    void showsNothingWhenNoPersonIsBound() {
        assertThat(nativeIds("SELECT id FROM robots")).isEmpty();
        assertThat(nativeIds("SELECT id FROM users")).isEmpty();
    }

    @Test
    void limitsNativeQueriesToTheCompanyOfThePerson() {
        context.callAs(principals.find("u-ca").orElseThrow(), () -> {
            assertThat(nativeIds("SELECT id FROM robots ORDER BY id")).containsExactly("rb-1", "rb-2");
            assertThat(nativeIds("SELECT id FROM companies")).containsExactly("co-1");
            assertThat(nativeIds("SELECT id FROM users ORDER BY id")).containsExactly("u-ca", "u-cu");
            assertThat(nativeIds("SELECT user_id FROM am_stores")).isEmpty();
            return null;
        });
    }

    @Test
    void doesNotLeakTheScopeToTheNextTransaction() {
        context.callAs(principals.find("u-admin").orElseThrow(), () -> nativeIds("SELECT id FROM robots"));

        assertThat(nativeIds("SELECT id FROM robots")).isEmpty();
    }

    @SuppressWarnings("unchecked")
    private List<String> nativeIds(String sql) {
        return transactions.execute(status -> entityManager.createNativeQuery(sql, String.class).getResultList());
    }
}
