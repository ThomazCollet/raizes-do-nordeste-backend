package br.com.raizesdonordeste.api.controller;

import br.com.raizesdonordeste.api.dto.request.CreateInternalUserRequest;
import br.com.raizesdonordeste.api.dto.request.RegisterClientRequest;
import br.com.raizesdonordeste.api.dto.response.UserResponse;
import br.com.raizesdonordeste.application.security.AuthenticatedUser;
import br.com.raizesdonordeste.application.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/usuarios")
@Tag(name = "Usuários")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Autocadastro de cliente")
    @SecurityRequirements
    public UserResponse register(@Valid @RequestBody RegisterClientRequest request) {
        return userService.registerClient(request);
    }

    @PostMapping("/internos")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','GERENTE')")
    @Operation(summary = "Cria um usuário interno")
    public UserResponse createInternal(@AuthenticationPrincipal AuthenticatedUser actor,
                                       @Valid @RequestBody CreateInternalUserRequest request) {
        return userService.createInternal(actor, request);
    }

    @GetMapping("/me")
    @Operation(summary = "Dados do usuário autenticado")
    public UserResponse me(@AuthenticationPrincipal AuthenticatedUser actor) {
        return userService.getMe(actor);
    }
}
