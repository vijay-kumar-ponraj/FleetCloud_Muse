package fleet.permissions.service;

import java.util.List;

/** One page of a list, sorted by id. The next cursor is null on the last page. */
public record CursorPage<T>(List<T> items, String nextCursor) {}
