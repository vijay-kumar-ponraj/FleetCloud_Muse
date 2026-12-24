package fleet.common.domain;

/**
 * The position in a list that is sorted by id. A client gets it as an opaque token, which works only on
 * the list that issued it.
 */
public final class PageCursor {

    private PageCursor() {}

    public static String encode(String list, String lastId) {
        throw new UnsupportedOperationException();
    }

    /**
     * Returns the last id of the previous page, or null when there is no cursor, which means the first
     * page.
     *
     * @throws InvalidRequestException if the cursor was not issued by this list
     */
    public static String decode(String list, String cursor) {
        throw new UnsupportedOperationException();
    }
}
