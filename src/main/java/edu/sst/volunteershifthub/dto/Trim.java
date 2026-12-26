package edu.sst.volunteershifthub.dto;

import java.util.List;

/** Trims request text before it is validated, so length rules apply to the trimmed value. */
final class Trim {

    private Trim() {
    }

    static String text(String value) {
        return value == null ? null : value.strip();
    }

    static List<String> all(List<String> values) {
        return values == null ? null : values.stream().map(Trim::text).toList();
    }
}
