package fleet.permissions.service;

import fleet.common.domain.PageCursor;
import fleet.permissions.persistence.Specifications;
import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/** Reads one page of records in id order. */
final class Pages {

    private Pages() {}

    static <E, R> CursorPage<R> read(
            String list,
            JpaSpecificationExecutor<E> repository,
            Specification<E> scope,
            String cursor,
            int limit,
            Function<E, String> id,
            Function<E, R> response) {
        // One record more than asked for shows whether another page follows.
        List<E> found = repository.findBy(
                scope.and(Specifications.after(PageCursor.decode(list, cursor))),
                query -> query.sortBy(Sort.by("id")).limit(limit + 1).all());
        List<E> page = found.stream().limit(limit).toList();
        String next = found.size() > limit ? PageCursor.encode(list, id.apply(page.getLast())) : null;
        return new CursorPage<>(page.stream().map(response).toList(), next);
    }
}
