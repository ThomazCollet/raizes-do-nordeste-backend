package br.com.raizesdonordeste.application.service;

import br.com.raizesdonordeste.api.dto.request.CreateUnitRequest;
import br.com.raizesdonordeste.api.dto.request.UpdateUnitRequest;
import br.com.raizesdonordeste.api.dto.response.PagedResponseDTO;
import br.com.raizesdonordeste.api.dto.response.UnitResponse;
import br.com.raizesdonordeste.domain.entity.Unit;
import br.com.raizesdonordeste.domain.exception.BusinessRuleException;
import br.com.raizesdonordeste.domain.exception.ResourceNotFoundException;
import br.com.raizesdonordeste.domain.repository.UnitRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UnitServiceTest {

    @Mock
    private UnitRepository unitRepository;

    @InjectMocks
    private UnitService unitService;

    @Test
    @DisplayName("list deve devolver apenas unidades ativas e em base 1 no DTO")
    void list_ShouldReturnOnlyActiveUnitsInBase1() {
        Unit unit = createUnitWithId(1L, "Recife Matriz", "Recife");
        Pageable pageable = PageRequest.of(0, 10);
        when(unitRepository.findByActiveTrue(pageable))
                .thenReturn(new PageImpl<>(List.of(unit), pageable, 1));

        PagedResponseDTO<UnitResponse> result = unitService.list(pageable);

        assertNotNull(result);
        assertEquals(1, result.page());
        assertEquals(1, result.content().size());
        assertEquals("Recife Matriz", result.content().get(0).nome());
    }

    @Test
    @DisplayName("getActive deve lançar ResourceNotFoundException para id inexistente")
    void getActive_NonExistingId_ShouldThrowResourceNotFoundException() {
        when(unitRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> unitService.getActive(99L));
    }

    @Test
    @DisplayName("getActive deve lançar ResourceNotFoundException para unidade inativa")
    void getActive_InactiveUnit_ShouldThrowResourceNotFoundException() {
        Unit unit = createUnitWithId(1L, "Olinda", "Olinda");
        unit.deactivate();
        when(unitRepository.findById(1L)).thenReturn(Optional.of(unit));

        assertThrows(ResourceNotFoundException.class, () -> unitService.getActive(1L));
    }

    @Test
    @DisplayName("create deve salvar e retornar UnitResponse")
    void create_ShouldSaveAndReturnUnitResponse() {
        CreateUnitRequest request = new CreateUnitRequest("Caruaru Central", "Caruaru");
        when(unitRepository.save(any(Unit.class))).thenAnswer(invocation -> {
            Unit u = invocation.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 10L);
            return u;
        });

        UnitResponse response = unitService.create(request);

        assertNotNull(response);
        assertEquals(10L, response.id());
        assertEquals("Caruaru Central", response.nome());
        assertEquals("Caruaru", response.cidade());
        assertTrue(response.ativa());
    }

    @Test
    @DisplayName("update parcial com apenas cidade deve atualizar cidade e manter nome")
    void update_OnlyCity_ShouldUpdateCityAndKeepName() {
        Unit unit = createUnitWithId(1L, "Recife Matriz", "Recife");
        UpdateUnitRequest request = new UpdateUnitRequest(null, "Jaboatão", null);
        when(unitRepository.findById(1L)).thenReturn(Optional.of(unit));

        UnitResponse response = unitService.update(1L, request);

        assertNotNull(response);
        assertEquals("Recife Matriz", response.nome());
        assertEquals("Jaboatão", response.cidade());
        assertTrue(response.ativa());
    }

    @Test
    @DisplayName("update parcial com ativa=false deve desativar unidade")
    void update_OnlyAtivaFalse_ShouldDeactivateUnit() {
        Unit unit = createUnitWithId(1L, "Recife Matriz", "Recife");
        UpdateUnitRequest request = new UpdateUnitRequest(null, null, false);
        when(unitRepository.findById(1L)).thenReturn(Optional.of(unit));

        UnitResponse response = unitService.update(1L, request);

        assertNotNull(response);
        assertEquals("Recife Matriz", response.nome());
        assertEquals("Recife", response.cidade());
        assertFalse(response.ativa());
    }

    @Test
    @DisplayName("update sem campos informados deve lançar BusinessRuleException")
    void update_NoFieldsProvided_ShouldThrowBusinessRuleException() {
        UpdateUnitRequest request = new UpdateUnitRequest(null, null, null);

        BusinessRuleException exception = assertThrows(
                BusinessRuleException.class,
                () -> unitService.update(1L, request)
        );

        assertEquals("Informe ao menos um campo para atualizar.", exception.getMessage());
    }

    @Test
    @DisplayName("update com id inexistente deve lançar ResourceNotFoundException")
    void update_NonExistingId_ShouldThrowResourceNotFoundException() {
        UpdateUnitRequest request = new UpdateUnitRequest("Novo Nome", null, null);
        when(unitRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> unitService.update(99L, request));
    }

    private Unit createUnitWithId(Long id, String name, String city) {
        Unit unit = Unit.create(name, city);
        ReflectionTestUtils.setField(unit, "id", id);
        return unit;
    }
}
