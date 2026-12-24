package fleet.permissions.service;

import fleet.permissions.domain.AuthzPolicy;
import fleet.permissions.persistence.CompanyRepository;
import jakarta.persistence.EntityManager;

public class CompanyService {

    public CompanyService(
            CompanyRepository companies, EntityManager entityManager, AuthzPolicy policy, TenantContext context) {}

    public CursorPage<CompanyResponse> list(String cursor, int limit) {
        throw new UnsupportedOperationException();
    }

    public CompanyResponse get(String id) {
        throw new UnsupportedOperationException();
    }

    public CompanyResponse create(CreateCompanyRequest request) {
        throw new UnsupportedOperationException();
    }

    public CompanyResponse rename(String id, RenameRequest request) {
        throw new UnsupportedOperationException();
    }
}
