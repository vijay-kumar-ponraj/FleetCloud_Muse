package fleet.permissions.service;

import java.util.Map;
import fleet.common.logging.FleetCloudLoggerStore;
import fleet.common.domain.Action;
import fleet.common.domain.ConflictException;
import fleet.common.domain.ForbiddenException;
import fleet.common.domain.InvalidRequestException;
import fleet.common.domain.NotFoundException;
import fleet.common.persistence.Store;
import fleet.permissions.Constants;
import fleet.permissions.domain.AuthzPolicy;
import fleet.permissions.domain.Role;
import fleet.permissions.domain.Target;
import fleet.permissions.persistence.AssignedStore;
import fleet.permissions.persistence.CompanyRepository;
import fleet.permissions.persistence.Specifications;
import fleet.permissions.persistence.StoreRepository;
import fleet.permissions.persistence.UserAccount;
import fleet.permissions.persistence.UserAccountRepository;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserAccountRepository users;
    private final CompanyRepository companies;
    private final StoreRepository stores;
    private final EntityManager entityManager;
    private final AuthzPolicy policy;
    private final TenantContext context;
    private final PrincipalService principals;

    public UserService(
            UserAccountRepository users,
            CompanyRepository companies,
            StoreRepository stores,
            EntityManager entityManager,
            AuthzPolicy policy,
            TenantContext context,
            PrincipalService principals) {
        this.users = users;
        this.companies = companies;
        this.stores = stores;
        this.entityManager = entityManager;
        this.policy = policy;
        this.context = context;
        this.principals = principals;
    }

    @Transactional(readOnly = true)
    public CursorPage<UserResponse> list(String cursor, int limit) {
        return Pages.read(
                "users",
                users,
                Specifications.users(policy.companyScope(context.require())),
                cursor,
                limit,
                UserAccount::getId,
                UserService::response);
    }

    @Transactional(readOnly = true)
    public UserResponse get(String id) {
        return response(readable(id));
    }

    @Transactional
    public UserResponse create(CreateUserRequest request) {
        Role role = Role.fromText(request.role());
        if (role.isStaff() != (request.companyId() == null)) {
            throw new InvalidRequestException("A company role needs a company, and a staff role has none");
        }
        if (request.companyId() != null && companies.findById(request.companyId()).isEmpty()) {
            throw new NotFoundException(Constants.NO_SUCH_RECORD);
        }
        requireWrite(request.companyId());
        if (users.existsById(request.id())) {
            throw new ConflictException(Constants.ID_TAKEN);
        }
        UserAccount user = new UserAccount(request.id(), role, request.companyId(), true);
        entityManager.persist(user);
        principals.forget(user.getId());
        FleetCloudLoggerStore.USER_CREATED.logAfterCommit(Map.of("target_user_id", user.getId(), "role", user.getRole().text()));
        return response(user);
    }

    @Transactional
    public UserResponse update(String id, UpdateUserRequest request) {
        UserAccount user = readable(id);
        requireWrite(user.getCompanyId());
        if (request.role() != null) {
            changeRole(user, Role.fromText(request.role()));
        }
        if (request.active() != null) {
            user.setActive(request.active());
        }
        principals.forget(id);
        FleetCloudLoggerStore.USER_UPDATED.logAfterCommit(Map.of(
                "target_user_id", id,
                "role", user.getRole().text(),
                "active", String.valueOf(user.isActive())));
        return response(user);
    }

    @Transactional
    public void assign(String id, AssignmentsRequest request) {
        UserAccount user = readable(id);
        requireWrite(user.getCompanyId());
        switch (user.getRole()) {
            case COMPANY_USER -> {
                if (!request.companyIds().isEmpty()) {
                    throw new InvalidRequestException("A company user is assigned stores only");
                }
                List<AssignedStore> assigned = assignedStores(request.storeIds());
                if (!assigned.stream().allMatch(store -> store.companyId().equals(user.getCompanyId()))) {
                    throw new InvalidRequestException("Every store must belong to the company of the user");
                }
                user.assignStores(assigned);
            }
            case ACCOUNT_MANAGER -> {
                if (!request.companyIds().stream().allMatch(companies::existsById)) {
                    throw new InvalidRequestException("Unknown company");
                }
                user.assignManaged(request.companyIds(), assignedStores(request.storeIds()));
            }
            case ADMIN, COMPANY_ADMIN -> throw new InvalidRequestException("This role has no assignments");
        }
        principals.forget(id);
        FleetCloudLoggerStore.USER_ASSIGNED.logAfterCommit(Map.of("target_user_id", id));
    }

    private void changeRole(UserAccount user, Role role) {
        if (role.isStaff() != user.getRole().isStaff()) {
            throw new InvalidRequestException("A user cannot change between staff and company roles");
        }
        if (role != user.getRole()) {
            user.changeRole(role);
            user.assignStores(Set.of());
            user.assignManaged(Set.of(), Set.of());
        }
    }

    private List<AssignedStore> assignedStores(Set<String> storeIds) {
        return storeIds.stream()
                .map(storeId -> stores.findById(storeId)
                        .orElseThrow(() -> new InvalidRequestException("Unknown store")))
                .map(UserService::assigned)
                .toList();
    }

    private static AssignedStore assigned(Store store) {
        return new AssignedStore(store.getCompanyId(), store.getId());
    }

    private UserAccount readable(String id) {
        return users.findById(id)
                .filter(user -> policy.allows(context.require(), Action.READ, Target.user(user.getCompanyId())))
                .orElseThrow(() -> new NotFoundException(Constants.NO_SUCH_RECORD));
    }

    private void requireWrite(String companyId) {
        if (!policy.allows(context.require(), Action.WRITE, Target.user(companyId))) {
            throw new ForbiddenException(Constants.NOT_ALLOWED);
        }
    }

    private static UserResponse response(UserAccount user) {
        return new UserResponse(user.getId(), user.getRole().text(), user.getCompanyId(), user.isActive());
    }
}
