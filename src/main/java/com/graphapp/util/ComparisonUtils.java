package com.graphapp.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public final class ComparisonUtils {

    private ComparisonUtils() {}

    /**
     * JSON-aware comparison with normalized string fallback.
     * Reused by both TestCaseRunner and AdminDashboardServiceImpl.
     */
    public static boolean matches(String actual, String expected) {
        try {
            ObjectMapper mapper = new ObjectMapper();
            JsonNode actualNode = mapper.readTree(actual);
            JsonNode expectedNode = mapper.readTree(expected);
            return actualNode.equals(expectedNode);
        } catch (Exception e) {
            return normalize(actual).equals(normalize(expected));
        }
    }

    public static String normalize(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }
}
