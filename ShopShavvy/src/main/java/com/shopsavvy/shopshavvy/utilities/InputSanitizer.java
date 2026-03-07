package com.shopsavvy.shopshavvy.utilities;

import org.springframework.stereotype.Component;

@Component
public class InputSanitizer {
    public String sanitizeName(String name) {
        return name.trim()
                .replaceAll("\\s{2,}", " ")
                .replaceAll("[<>\"']", "");
    }

    public String sanitizeDescription(String desc) {
        if (desc == null) return null;
        return desc.trim()
                .replaceAll("<script[^>]*>.*?</script>", ""); // Basic XSS prevention
    }
}
