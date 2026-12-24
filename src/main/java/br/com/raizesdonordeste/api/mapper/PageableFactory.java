package br.com.raizesdonordeste.api.mapper;

import br.com.raizesdonordeste.api.exception.ErrorDetail;
import br.com.raizesdonordeste.api.exception.RequestValidationException;
import br.com.raizesdonordeste.application.config.AppProperties;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class PageableFactory {

    private final AppProperties appProperties;

    public PageableFactory(AppProperties appProperties) {
        this.appProperties = appProperties;
    }

    public Pageable create(Integer page, Integer limit, Sort sort) {
        int pageNumber = page != null ? page : 1;
        int limitSize = limit != null ? limit : appProperties.pagination().defaultLimit();
        int maxLimit = appProperties.pagination().maxLimit();

        List<ErrorDetail> errors = new ArrayList<>();

        if (pageNumber < 1) {
            errors.add(new ErrorDetail("page", "O número da página deve ser maior ou igual a 1."));
        }

        if (limitSize < 1) {
            errors.add(new ErrorDetail("limit", "O tamanho da página deve ser maior ou igual a 1."));
        } else if (limitSize > maxLimit) {
            errors.add(new ErrorDetail("limit", String.format("O tamanho da página não pode ser maior que %d.", maxLimit)));
        }

        if (!errors.isEmpty()) {
            throw new RequestValidationException(errors);
        }

        Sort effectiveSort = sort != null ? sort : Sort.unsorted();
        return PageRequest.of(pageNumber - 1, limitSize, effectiveSort);
    }

    public Pageable create(Integer page, Integer limit) {
        return create(page, limit, Sort.unsorted());
    }
}
