package edu.sst.volunteershifthub.service;

import edu.sst.volunteershifthub.exception.InvalidRequestException;
import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/** Tag rules shared by both services. */
final class Tags {

    private static final int MAX_LENGTH = 40;

    private Tags() {
    }

    /** Lower-cases tags, which also removes duplicates such as "Cleanup" and "cleanup". */
    static Set<String> normalize(Collection<String> tags) {
        Set<String> normalized = new HashSet<>();
        for (String tag : tags) {
            normalized.add(normalize(tag));
        }
        return normalized;
    }

    /** Checks the length again because a few letters become longer in lower case. */
    static String normalize(String tag) {
        String normalized = tag.strip().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty() || normalized.length() > MAX_LENGTH) {
            throw new InvalidRequestException("A tag must have 1 to " + MAX_LENGTH + " characters");
        }
        return normalized;
    }
}
