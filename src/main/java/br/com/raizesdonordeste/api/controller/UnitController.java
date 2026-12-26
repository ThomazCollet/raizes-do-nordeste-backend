package br.com.raizesdonordeste.api.controller;

import br.com.raizesdonordeste.api.dto.request.CreateUnitRequest;
import br.com.raizesdonordeste.api.dto.request.UpdateUnitRequest;
import br.com.raizesdonordeste.api.dto.response.PagedResponseDTO;
import br.com.raizesdonordeste.api.dto.response.UnitResponse;
import br.com.raizesdonordeste.api.mapper.PageableFactory;
import br.com.raizesdonordeste.application.service.UnitService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/unidades")
@Tag(name = "Unidades", description = "Endpoints de gestão e consulta de unidades")
public class UnitController {

    private final UnitService unitService;
    private final PageableFactory pageableFactory;

    public UnitController(UnitService unitService, PageableFactory pageableFactory) {
        this.unitService = unitService;
        this.pageableFactory = pageableFactory;
    }

    @SecurityRequirements
    @Operation(summary = "Listar unidades ativas")
    @ApiResponse(responseCode = "200", description = "Unidades ativas listadas com sucesso")
    @GetMapping
    public ResponseEntity<PagedResponseDTO<UnitResponse>> list(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer limit) {
        Pageable pageable = pageableFactory.create(page, limit, Sort.by("id"));
        return ResponseEntity.ok(unitService.list(pageable));
    }

    @SecurityRequirements
    @Operation(summary = "Buscar unidade por ID")
    @ApiResponse(responseCode = "200", description = "Unidade encontrada com sucesso")
    @ApiResponse(responseCode = "404", description = "Unidade não encontrada ou inativa")
    @GetMapping("/{id}")
    public ResponseEntity<UnitResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(unitService.getActive(id));
    }

    @Operation(summary = "Cadastrar unidade")
    @ApiResponse(responseCode = "201", description = "Unidade cadastrada com sucesso")
    @ApiResponse(responseCode = "400", description = "Requisição malformada")
    @ApiResponse(responseCode = "401", description = "Não autenticado")
    @ApiResponse(responseCode = "403", description = "Acesso negado")
    @ApiResponse(responseCode = "422", description = "Dados de entrada inválidos")
    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UnitResponse> create(@Valid @RequestBody CreateUnitRequest request) {
        UnitResponse response = unitService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(response);
    }

    @Operation(summary = "Atualizar unidade")
    @ApiResponse(responseCode = "200", description = "Unidade atualizada com sucesso")
    @ApiResponse(responseCode = "400", description = "Requisição malformada")
    @ApiResponse(responseCode = "401", description = "Não autenticado")
    @ApiResponse(responseCode = "403", description = "Acesso negado")
    @ApiResponse(responseCode = "404", description = "Unidade não encontrada")
    @ApiResponse(responseCode = "422", description = "Regra de negócio violada ou dados inválidos")
    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UnitResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateUnitRequest request) {
        return ResponseEntity.ok(unitService.update(id, request));
    }
}
