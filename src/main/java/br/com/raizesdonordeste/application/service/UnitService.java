package br.com.raizesdonordeste.application.service;

import br.com.raizesdonordeste.api.dto.request.CreateUnitRequest;
import br.com.raizesdonordeste.api.dto.request.UpdateUnitRequest;
import br.com.raizesdonordeste.api.dto.response.PagedResponseDTO;
import br.com.raizesdonordeste.api.dto.response.UnitResponse;
import br.com.raizesdonordeste.domain.entity.Unit;
import br.com.raizesdonordeste.domain.exception.BusinessRuleException;
import br.com.raizesdonordeste.domain.exception.ResourceNotFoundException;
import br.com.raizesdonordeste.domain.repository.UnitRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UnitService {

    private final UnitRepository unitRepository;

    public UnitService(UnitRepository unitRepository) {
        this.unitRepository = unitRepository;
    }

    public PagedResponseDTO<UnitResponse> list(Pageable pageable) {
        Page<Unit> page = unitRepository.findByActiveTrue(pageable);
        return PagedResponseDTO.from(page, UnitResponse::from);
    }

    public UnitResponse getActive(Long id) {
        Unit unit = unitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Unit", id));

        if (!unit.isActive()) {
            throw new ResourceNotFoundException("Unit", id);
        }

        return UnitResponse.from(unit);
    }

    @Transactional
    public UnitResponse create(CreateUnitRequest request) {
        Unit unit = Unit.create(request.nome(), request.cidade());
        unit = unitRepository.save(unit);
        return UnitResponse.from(unit);
    }

    @Transactional
    public UnitResponse update(Long id, UpdateUnitRequest request) {
        if (request.nome() == null && request.cidade() == null && request.ativa() == null) {
            throw new BusinessRuleException("Informe ao menos um campo para atualizar.");
        }

        Unit unit = unitRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Unit", id));

        String nome = request.nome() != null ? request.nome() : unit.getName();
        String cidade = request.cidade() != null ? request.cidade() : unit.getCity();
        unit.update(nome, cidade);

        if (request.ativa() != null) {
            if (request.ativa()) {
                unit.activate();
            } else {
                unit.deactivate();
            }
        }

        return UnitResponse.from(unit);
    }
}
