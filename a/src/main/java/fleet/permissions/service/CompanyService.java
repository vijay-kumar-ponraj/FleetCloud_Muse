package fleet.permissions.service;

import java.util.Map;
import fleet.common.logging.FleetCloudLoggerStore;
import fleet.common.domain.Action;
import fleet.common.domain.ConflictException;
import fleet.common.domain.ForbiddenException;
import fleet.common.domain.NotFoundException;
import fleet.common.persistence.Company;
import fleet.permissions.Constants;
import fleet.permissions.domain.AuthzPolicy;
import fleet.permissions.domain.Target;
import fleet.permissions.persistence.CompanyRepository;
import fleet.permissions.persistence.Specifications;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CompanyService {

    private final CompanyRepository companies;
    private final EntityManager entityManager;
    private final AuthzPolicy policy;
    private final TenantContext context;

    public CompanyService(
            CompanyRepository companies, EntityManager entityManager, AuthzPolicy policy, TenantContext context) {
        this.companies = companies;
        this.entityManager = entityManager;
        this.policy = policy;
        this.context = context;
    }

    @Transactional(readOnly = true)
    public CursorPage<CompanyResponse> list(String cursor, int limit) {
        return Pages.read(
                "companies",
                companies,
                Specifications.companies(policy.companyScope(context.require())),
                cursor,
                limit,
                Company::getId,
                CompanyService::response);
    }

    @Transactional(readOnly = true)
    public CompanyResponse get(String id) {
        return response(readable(id));
    }

    @Transactional
    public CompanyResponse create(CreateCompanyRequest request) {
        if (!policy.allows(context.require(), Action.WRITE, Target.company(request.id()))) {
            throw new ForbiddenException(Constants.NOT_ALLOWED);
        }
        if (companies.existsById(request.id())) {
            throw new ConflictException(Constants.ID_TAKEN);
        }
        Company company = new Company(request.id(), request.name());
        entityManager.persist(company);
        FleetCloudLoggerStore.COMPANY_CREATED.logAfterCommit(Map.of("company_id", company.getId()));
        return response(company);
    }

    @Transactional
    public CompanyResponse rename(String id, RenameRequest request) {
        Company company = readable(id);
        if (!policy.allows(context.require(), Action.WRITE, Target.company(id))) {
            throw new ForbiddenException(Constants.NOT_ALLOWED);
        }
        company.rename(request.name());
        FleetCloudLoggerStore.COMPANY_RENAMED.logAfterCommit(Map.of("company_id", id));
        return response(company);
    }

    private Company readable(String id) {
        return companies.findById(id)
                .filter(found -> policy.allows(context.require(), Action.READ, Target.company(id)))
                .orElseThrow(() -> new NotFoundException(Constants.NO_SUCH_RECORD));
    }

    private static CompanyResponse response(Company company) {
        return new CompanyResponse(company.getId(), company.getName());
    }
}
