package fleet.common.domain;

import fleet.common.Constants;
import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * The position in a list that is sorted by id. A client gets it as an opaque token, which works only on
 * the list that issued it. The token is not a secret. A changed token can only move the starting point,
 * because every page is still limited to what the caller may see.
 */
public final class PageCursor {

    private PageCursor() {}

    public static String encode(String list, String lastId) {
        String text = prefix(list) + lastId;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Returns the last id of the previous page, or null when there is no cursor, which means the first
     * page.
     *
     * @throws InvalidRequestException if the cursor was not issued by this list
     */
    public static String decode(String list, String cursor) {
        if (cursor == null) {
            return null;
        }
        String text;
        try {
            text = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            throw new InvalidRequestException(Constants.PageCursor.INVALID);
        }
        String prefix = prefix(list);
        if (!text.startsWith(prefix) || text.length() == prefix.length() || text.indexOf(0) >= 0) {
            throw new InvalidRequestException(Constants.PageCursor.INVALID);
        }
        return text.substring(prefix.length());
    }

    private static String prefix(String list) {
        return Constants.PageCursor.VERSION + ":" + list + ":";
    }
}
