package com.shopsavvy.shopshavvy;

import com.shopsavvy.shopshavvy.utilities.InputSanitizer;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class InputSanitizerTests {
    private final InputSanitizer sanitizer = new InputSanitizer();

    @Test
    void sanitizeName_shouldStripSqlInjection() {
        String malicious = "Product'; DROP TABLE products; --";
        String safe = sanitizer.sanitizeName(malicious);
        assertFalse(safe.contains("DROP"), "SQL keyword must be stripped");
        assertFalse(safe.contains("'"),   "Single quote must be stripped");
        assertFalse(safe.contains(";"),   "Semicolon must be stripped");
    }

    @Test
    void sanitizeDescription_shouldStripXssScript() {
        String xss = "Nice product<script>alert('xss')</script>buy now";
        String safe = sanitizer.sanitizeDescription(xss);
        assertFalse(safe.contains("<script>"), "Script tag must be removed");
        assertTrue(safe.contains("Nice product"), "Real content preserved");
    }

    @Test
    void sanitizeName_shouldHandleNull() {
        assertNull(sanitizer.sanitizeName(null));
    }
}
