package fleet.permissions.persistence;

import fleet.common.persistence.Store;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StoreRepository extends JpaRepository<Store, String> {}
