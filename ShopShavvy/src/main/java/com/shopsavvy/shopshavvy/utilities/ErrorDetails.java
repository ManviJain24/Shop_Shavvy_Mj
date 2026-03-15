package com.shopsavvy.shopshavvy.utilities;

import java.time.LocalDateTime;

public record ErrorDetails(
        LocalDateTime timestamp,
        String message,
        String details) {
}