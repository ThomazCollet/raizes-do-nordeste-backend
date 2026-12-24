package br.com.raizesdonordeste.application.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "app")
public record AppProperties(
        @Valid @NotNull Jwt jwt,
        @Valid @NotNull Order order,
        @Valid @NotNull Loyalty loyalty,
        @Valid @NotNull Payment payment,
        @Valid @NotNull Pagination pagination
) {

    public record Jwt(
            @NotBlank(message = "O segredo do JWT não pode estar em branco")
            @Size(min = 32, message = "O segredo do JWT deve ter no mínimo 32 caracteres")
            String secret,
            long expirationSeconds
    ) {}

    public record Order(
            int paymentExpirationMinutes,
            long expirationCheckIntervalMs
    ) {}

    public record Loyalty(
            int pointsPerReal
    ) {}

    public record Payment(
            boolean simulationEnabled
    ) {}

    public record Pagination(
            int defaultLimit,
            int maxLimit
    ) {}
}
