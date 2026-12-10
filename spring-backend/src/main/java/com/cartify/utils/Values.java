package com.cartify.utils;

import com.cartify.exceptions.ApiException;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

public final class Values {
    private Values() {}

    public static String required(String value, String label) {
        if (value == null || value.isBlank()) throw ApiException.bad(label + " is required");
        return value.strip();
    }

    public static String text(String value) { return value == null ? "" : value; }
    public static String lower(String value) { return value.strip().toLowerCase(Locale.ROOT); }
    public static String upper(String value) { return value.strip().toUpperCase(Locale.ROOT); }

    public static Map<String, Object> object(Object... pairs) {
        Map<String, Object> result = new LinkedHashMap<>();
        for (int i = 0; i < pairs.length; i += 2) result.put((String) pairs[i], pairs[i + 1]);
        return result;
    }
}
