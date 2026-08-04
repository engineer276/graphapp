package com.graphapp.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComparisonUtilsTest {

    @Test
    void identicalJsonObjectsMatch() {
        assertTrue(ComparisonUtils.matches("{\"A\":0,\"B\":1,\"C\":3}", "{\"A\":0,\"B\":1,\"C\":3}"));
    }

    @Test
    void sameJsonDifferentFormattingMatches() {
        assertTrue(ComparisonUtils.matches("{\"A\":0,\"B\":1,\"C\":3}\n", "{\"A\":0,\"B\":1,\"C\":3}"));
        String pretty = "{\n  \"A\": 0,\n  \"B\": 1,\n  \"C\": 3\n}";
        assertTrue(ComparisonUtils.matches(pretty, "{\"A\":0,\"B\":1,\"C\":3}"));
    }

    @Test
    void nonJsonTrailingWhitespaceMatches() {
        assertTrue(ComparisonUtils.matches("abc  ", "abc"));
    }

    @Test
    void nonJsonInternalSpacingMatches() {
        assertTrue(ComparisonUtils.matches("a b", "a  b"));
    }

    @Test
    void semanticallyDifferentJsonFails() {
        assertFalse(ComparisonUtils.matches("{\"A\":1}", "{\"A\":2}"));
    }

    @Test
    void nullActualDoesNotThrow() {
        assertFalse(ComparisonUtils.matches(null, "x"));
    }

    @Test
    void nullExpectedDoesNotThrow() {
        assertFalse(ComparisonUtils.matches("x", null));
    }

    @Test
    void bothNullMatch() {
        assertTrue(ComparisonUtils.matches(null, null));
    }

    @Test
    void adminReviewReportedCasesPass() {
        assertTrue(ComparisonUtils.matches("{\"A\": 0, \"B\": 1, \"C\": 3}", "{ \"A\": 0, \"B\": 1, \"C\": 3 }"));
        assertTrue(ComparisonUtils.matches("{\"S\": 0, \"A\": 4, \"B\": 2, \"C\": 9, \"D\": 11}", "{ \"S\": 0, \"A\": 4, \"B\": 2, \"C\": 9, \"D\": 11 }"));
    }
}
