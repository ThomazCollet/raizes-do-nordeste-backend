package br.com.raizesdonordeste.api.dto.response;

public record LoginResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        UserResponse usuario
) {
}
