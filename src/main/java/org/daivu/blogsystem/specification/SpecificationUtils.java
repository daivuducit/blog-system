package org.daivu.blogsystem.specification;

final class SpecificationUtils {

    static final char LIKE_ESCAPE = '!';

    private SpecificationUtils() {
    }

    static String containsPattern(String raw) {
        String escaped = raw.trim().toLowerCase()
                .replace("!", "!!")
                .replace("%", "!%")
                .replace("_", "!_");
        return "%" + escaped + "%";
    }

    static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
