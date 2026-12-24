package fleet.permissions.persistence;

import fleet.common.persistence.Company;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CompanyRepository extends JpaRepository<Company, String> {}
