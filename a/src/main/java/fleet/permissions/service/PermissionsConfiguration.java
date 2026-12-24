package fleet.permissions.service;

import com.github.benmanes.caffeine.cache.Ticker;
import fleet.permissions.domain.AuthzPolicy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class PermissionsConfiguration {

    @Bean
    AuthzPolicy authzPolicy() {
        return new AuthzPolicy();
    }

    @Bean
    PrincipalService principalService(PrincipalSource source) {
        return new PrincipalService(source, Ticker.systemTicker());
    }
}
