package org.daivu.blogsystem.util;

import java.util.Locale;

public final class UsernameUtils {

    public static final String PATTERN = "^[A-Za-z0-9_]+$";

    private UsernameUtils() {
    }

    public static String normalize(String raw) {
        return raw == null ? null : raw.trim().toLowerCase(Locale.ROOT);
    }
}
