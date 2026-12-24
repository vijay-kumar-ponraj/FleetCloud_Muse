package fleet.permissions.service;

import com.github.benmanes.caffeine.cache.Ticker;
import fleet.permissions.domain.AuthzPolicy;
import jakarta.persistence.EntityManagerFactory;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

@Configuration(proxyBeanMethods = false)
class PermissionsConfiguration {

    @Bean
    AuthzPolicy authzPolicy() {
        return new AuthzPolicy();
    }

    @Bean
    PlatformTransactionManager transactionManager(
            EntityManagerFactory factory, TenantContext context, AuthzPolicy policy) {
        return new TenantTransactionManager(factory, context, policy);
    }

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }

    @Bean
    PrincipalService principalService(PrincipalSource source) {
        return new PrincipalService(source, Ticker.systemTicker());
    }
}
