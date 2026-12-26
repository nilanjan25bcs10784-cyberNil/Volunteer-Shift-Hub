package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.exception.InvalidRequestException;
import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Paging rules shared by both services. */
final class Paging {

    private static final Sort BY_ID = Sort.by("id");

    private Paging() {
    }

    /** Runs a repository query for one page, sorted by ID ascending. */
    static <T> Page<T> fetch(int page, int size, Function<Pageable, Page<T>> query) {
        if (page < 0 || size < 1 || size > 100) {
            throw new InvalidRequestException("page must be 0 or more and size must be from 1 to 100");
        }
        Pageable requested = PageRequest.of(page, size, BY_ID);
        if (requested.getOffset() > Integer.MAX_VALUE) {
            // JPA cannot skip this many rows. The page is out of range, so only the total is needed.
            long total = query.apply(PageRequest.of(0, 1, BY_ID)).getTotalElements();
            return new PageImpl<>(List.of(), requested, total);
        }
        return query.apply(requested);
    }

    static boolean isFirst(Page<?> page) {
        return page.getNumber() == 0 || page.getTotalElements() == 0;
    }

    static boolean isLast(Page<?> page) {
        return page.getNumber() >= page.getTotalPages() - 1;
    }
}
