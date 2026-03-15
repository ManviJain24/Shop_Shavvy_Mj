package com.shopsavvy.shopshavvy.dto.login;

import java.util.Set;

public record LoginResponseDTO(
        String accessToken,
        String refreshToken,
        String email,
        Set<String> role) {
}