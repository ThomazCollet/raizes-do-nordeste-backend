package br.com.raizesdonordeste.api.dto.request;

import jakarta.validation.constraints.Size;

public record UpdateUnitRequest(
        @Size(max = 100)
        String nome,

        @Size(max = 100)
        String cidade,

        Boolean ativa
) {}
