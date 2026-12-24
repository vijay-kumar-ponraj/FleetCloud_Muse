package fleet.permissions.service;

import static fleet.common.domain.Action.READ;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import fleet.common.domain.ResourceRef;
import fleet.common.domain.ResourceType;
import fleet.permissions.People;
import fleet.permissions.domain.AuthzPolicy;
import fleet.permissions.domain.Target;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AccessServiceTest {

    private static final ResourceRef ROBOT = new ResourceRef(ResourceType.ROBOT, "rb-1");

    private final PrincipalService principals = mock(PrincipalService.class);
    private final TargetLookup targets = mock(TargetLookup.class);
    private final TenantContext context = new TenantContext();
    private final AccessService service = new AccessService(principals, targets, new AuthzPolicy(), context);

    @Test
    void appliesThePolicyWithinTheScopeOfThePerson() {
        when(principals.find("u-1")).thenReturn(Optional.of(People.companyAdmin()));
        when(targets.find(any()))
                .thenAnswer(call -> context.current().map(person -> Target.robot("co-1", "st-1")));

        assertThat(service.isAllowed("u-1", READ, ROBOT)).isTrue();
    }

    @Test
    void deniesAnUnknownUser() {
        when(principals.find("u-9")).thenReturn(Optional.empty());

        assertThat(service.isAllowed("u-9", READ, ROBOT)).isFalse();
    }

    @Test
    void deniesAnUnknownRecord() {
        when(principals.find("u-1")).thenReturn(Optional.of(People.admin()));
        when(targets.find(ROBOT)).thenReturn(Optional.empty());

        assertThat(service.isAllowed("u-1", READ, ROBOT)).isFalse();
    }
}
