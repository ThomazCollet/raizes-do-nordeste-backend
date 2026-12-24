package br.com.raizesdonordeste.api.dto.response;

import org.springframework.data.domain.Page;

import java.util.List;
import java.util.function.Function;

public record PagedResponseDTO<T>(
        List<T> content,
        int page,
        int limit,
        long totalElements,
        int totalPages
) {

    public PagedResponseDTO {
        content = content != null ? List.copyOf(content) : List.of();
    }

    public static <E, T> PagedResponseDTO<T> from(Page<E> page, Function<E, T> mapper) {
        List<T> mappedContent = page.getContent().stream().map(mapper).toList();
        return new PagedResponseDTO<>(
                mappedContent,
                page.getNumber() + 1,
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages()
        );
    }
}
