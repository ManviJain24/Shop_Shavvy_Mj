package com.shopsavvy.shopshavvy.utilities;

import org.springframework.stereotype.Component;

@Component
public class InputSanitizer {

    public String sanitizeName(String name) {
        if (name == null) return null;
        return name.trim()
                .replaceAll("\\s{2,}", " ")
                .replaceAll("[;\\-\\-\\/\\*]", "")
                .replaceAll("[<>\"']", "");
    }

    public String sanitizeDescription(String desc) {
        if (desc == null) return null;
        return desc.trim()
                .replaceAll("(?i)<script[^>]*>[\\s\\S]*?</script>", "")
                .replaceAll("<[^>]+>", "")
                .replaceAll("\\s{2,}", " ");
    }
}