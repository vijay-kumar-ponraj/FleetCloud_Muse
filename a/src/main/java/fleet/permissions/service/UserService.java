package fleet.permissions.service;

import fleet.permissions.domain.AuthzPolicy;
import fleet.permissions.persistence.CompanyRepository;
import fleet.permissions.persistence.StoreRepository;
import fleet.permissions.persistence.UserAccountRepository;
import jakarta.persistence.EntityManager;

public class UserService {

    public UserService(
            UserAccountRepository users,
            CompanyRepository companies,
            StoreRepository stores,
            EntityManager entityManager,
            AuthzPolicy policy,
            TenantContext context,
            PrincipalService principals) {}

    public CursorPage<UserResponse> list(String cursor, int limit) {
        throw new UnsupportedOperationException();
    }

    public UserResponse get(String id) {
        throw new UnsupportedOperationException();
    }

    public UserResponse create(CreateUserRequest request) {
        throw new UnsupportedOperationException();
    }

    public UserResponse update(String id, UpdateUserRequest request) {
        throw new UnsupportedOperationException();
    }

    public void assign(String id, AssignmentsRequest request) {
        throw new UnsupportedOperationException();
    }
}
