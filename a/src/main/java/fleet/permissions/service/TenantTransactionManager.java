package fleet.permissions.service;

import fleet.common.persistence.TenantFilter;
import fleet.permissions.domain.AuthzPolicy;
import fleet.permissions.domain.CompanyScope;
import fleet.permissions.domain.Principal;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import org.springframework.orm.jpa.EntityManagerHolder;
import org.springframework.orm.jpa.JpaTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Limits every transaction to the companies of the current person, in Hibernate and in the database. */
class TenantTransactionManager extends JpaTransactionManager {

    private final transient TenantContext context;
    private final transient AuthzPolicy policy;

    TenantTransactionManager(EntityManagerFactory factory, TenantContext context, AuthzPolicy policy) {
        super(factory);
        this.context = context;
        this.policy = policy;
    }

    @Override
    protected void doBegin(Object transaction, TransactionDefinition definition) {
        super.doBegin(transaction, definition);
        context.current().ifPresent(this::restrict);
    }

    private void restrict(Principal person) {
        CompanyScope scope = policy.tenantScope(person);
        EntityManager entityManager = ((EntityManagerHolder)
                        TransactionSynchronizationManager.getResource(obtainEntityManagerFactory()))
                .getEntityManager();
        // The third argument ends the settings with the transaction.
        entityManager.createNativeQuery(
                        "SELECT set_config('app.all_companies', :everything, true), "
                                + "set_config('app.company_ids', :companies, true)")
                .setParameter("everything", Boolean.toString(scope.all()))
                .setParameter("companies", String.join("\u001f", scope.companyIds()))
                .getSingleResult();
        if (!scope.all()) {
            TenantFilter.enable(entityManager, scope.companyIds());
        }
    }
}
