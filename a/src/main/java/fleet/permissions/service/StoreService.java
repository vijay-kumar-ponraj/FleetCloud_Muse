package fleet.permissions.service;

import fleet.common.domain.Action;
import fleet.common.domain.ConflictException;
import fleet.common.domain.ForbiddenException;
import fleet.common.domain.NotFoundException;
import fleet.common.persistence.Company;
import fleet.common.persistence.Store;
import fleet.permissions.Constants;
import fleet.permissions.domain.AuthzPolicy;
import fleet.permissions.domain.Target;
import fleet.permissions.persistence.CompanyRepository;
import fleet.permissions.persistence.Specifications;
import fleet.permissions.persistence.StoreRepository;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StoreService {

    private final StoreRepository stores;
    private final CompanyRepository companies;
    private final EntityManager entityManager;
    private final AuthzPolicy policy;
    private final TenantContext context;

    public StoreService(
            StoreRepository stores,
            CompanyRepository companies,
            EntityManager entityManager,
            AuthzPolicy policy,
            TenantContext context) {
        this.stores = stores;
        this.companies = companies;
        this.entityManager = entityManager;
        this.policy = policy;
        this.context = context;
    }

    @Transactional(readOnly = true)
    public CursorPage<StoreResponse> list(String cursor, int limit) {
        return Pages.read(
                "stores",
                stores,
                Specifications.stores(policy.storeScope(context.require())),
                cursor,
                limit,
                Store::getId,
                StoreService::response);
    }

    @Transactional(readOnly = true)
    public StoreResponse get(String id) {
        return response(readable(id));
    }

    @Transactional
    public StoreResponse create(CreateStoreRequest request) {
        Company company = companies.findById(request.companyId())
                .orElseThrow(() -> new NotFoundException(Constants.NO_SUCH_RECORD));
        requireWrite(Target.store(company.getId(), request.id()));
        if (stores.existsById(request.id())) {
            throw new ConflictException(Constants.ID_TAKEN);
        }
        Store store = new Store(request.id(), company, request.name());
        entityManager.persist(store);
        return response(store);
    }

    @Transactional
    public StoreResponse rename(String id, RenameRequest request) {
        Store store = readable(id);
        requireWrite(target(store));
        store.rename(request.name());
        return response(store);
    }

    @Transactional
    public void delete(String id) {
        Store store = readable(id);
        requireWrite(target(store));
        stores.delete(store);
    }

    private Store readable(String id) {
        return stores.findById(id)
                .filter(store -> policy.allows(context.require(), Action.READ, target(store)))
                .orElseThrow(() -> new NotFoundException(Constants.NO_SUCH_RECORD));
    }

    private void requireWrite(Target target) {
        if (!policy.allows(context.require(), Action.WRITE, target)) {
            throw new ForbiddenException(Constants.NOT_ALLOWED);
        }
    }

    private static Target target(Store store) {
        return Target.store(store.getCompanyId(), store.getId());
    }

    private static StoreResponse response(Store store) {
        return new StoreResponse(store.getId(), store.getCompanyId(), store.getName());
    }
}
