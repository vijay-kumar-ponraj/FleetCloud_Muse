package fleet.common.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PageCursorTest {

    @ParameterizedTest
    @ValueSource(strings = {"rb-1", "id:with:colons", "a b/c+d", "店-1"})
    void returnsTheIdThatItWasMadeFrom(String id) {
        String cursor = PageCursor.encode("robots", id);

        assertThat(cursor).matches("[A-Za-z0-9_-]+");
        assertThat(PageCursor.decode("robots", cursor)).isEqualTo(id);
    }

    @Test
    void meansTheFirstPageWhenThereIsNoCursor() {
        assertThat(PageCursor.decode("robots", null)).isNull();
    }

    @Test
    void rejectsACursorOfAnotherList() {
        String cursor = PageCursor.encode("stores", "st-1");

        assertThatThrownBy(() -> PageCursor.decode("robots", cursor)).isInstanceOf(InvalidRequestException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "rb-1", "%%%", "bm9uc2Vuc2U"})
    void rejectsATextThatIsNotACursor(String text) {
        assertThatThrownBy(() -> PageCursor.decode("robots", text)).isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void rejectsACursorWithoutAnId() {
        String cursor = Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString("v1:robots:".getBytes(StandardCharsets.UTF_8));

        assertThatThrownBy(() -> PageCursor.decode("robots", cursor)).isInstanceOf(InvalidRequestException.class);
    }

    @Test
    void rejectsACursorThatHidesAControlCharacter() {
        String cursor = PageCursor.encode("companies", "co\u0000");

        assertThatThrownBy(() -> PageCursor.decode("companies", cursor))
                .isInstanceOf(InvalidRequestException.class);
    }
}
