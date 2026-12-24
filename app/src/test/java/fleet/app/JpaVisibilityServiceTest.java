package fleet.app;

import static org.assertj.core.api.Assertions.assertThat;

import fleet.common.domain.AccessCheck;
import fleet.common.domain.Action;
import fleet.common.domain.ResourceRef;
import fleet.common.domain.ResourceType;
import fleet.permissions.service.VisibilityService;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;

class JpaVisibilityServiceTest extends DatabaseTest {

    @Autowired
    VisibilityService visibility;

    @Autowired
    AccessCheck access;

    @ParameterizedTest
    @ValueSource(strings = {"u-admin", "u-am-company", "u-am-store", "u-ca", "u-cu", "u-gone", "u-nobody"})
    void listsExactlyTheRobotsThatCheckAllows(String user) {
        List<String> allowed = Stream.of("rb-1", "rb-2", "rb-3")
                .filter(id -> access.isAllowed(user, Action.READ, new ResourceRef(ResourceType.ROBOT, id)))
                .toList();

        assertThat(visibility.visibleRobotIds(user)).isEqualTo(allowed);
    }

    @Test
    void showsAStoreManagerTheRobotsOfThatStore() {
        assertThat(visibility.visibleRobotIds("u-am-store")).containsExactly("rb-3");
        assertThat(visibility.visibleRobotIds("u-cu")).containsExactly("rb-1");
    }
}
