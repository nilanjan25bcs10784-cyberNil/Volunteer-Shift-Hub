package edu.sst.volunteershifthub.service;

import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Tag rules shared by both services. */
final class Tags {

    private Tags() {
    }

    /** Trims and lower-cases tags, which also removes duplicates such as "Cleanup" and "cleanup". */
    static Set<String> normalize(Collection<String> tags) {
        Set<String> normalized = new HashSet<>();
        for (String tag : tags) {
            normalized.add(tag.trim().toLowerCase(Locale.ROOT));
        }
        return normalized;
    }

    static String requireSearchTag(String tag) {
        if (tag.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tag must not be blank");
        }
        return tag.trim();
    }
}
