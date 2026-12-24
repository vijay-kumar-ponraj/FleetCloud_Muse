package fleet.permissions.service;

import fleet.permissions.domain.AuthzPolicy;
import fleet.permissions.persistence.CompanyRepository;
import fleet.permissions.persistence.StoreRepository;
import jakarta.persistence.EntityManager;

public class StoreService {

    public StoreService(
            StoreRepository stores,
            CompanyRepository companies,
            EntityManager entityManager,
            AuthzPolicy policy,
            TenantContext context) {}

    public CursorPage<StoreResponse> list(String cursor, int limit) {
        throw new UnsupportedOperationException();
    }

    public StoreResponse get(String id) {
        throw new UnsupportedOperationException();
    }

    public StoreResponse create(CreateStoreRequest request) {
        throw new UnsupportedOperationException();
    }

    public StoreResponse rename(String id, RenameRequest request) {
        throw new UnsupportedOperationException();
    }

    public void delete(String id) {
        throw new UnsupportedOperationException();
    }
}
