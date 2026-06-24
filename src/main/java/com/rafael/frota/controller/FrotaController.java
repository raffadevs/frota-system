package com.rafael.frota.controller;

import com.rafael.frota.dto.FrotaDTO.*;
import com.rafael.frota.service.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/auth")
@RequiredArgsConstructor @Tag(name = "Autenticação")
class AuthController {
    private final AuthService authService;

    @PostMapping("/login")
    @Operation(summary = "Login no sistema")
    public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(authService.login(req));
    }
}

@RestController @RequestMapping("/api/usuarios")
@RequiredArgsConstructor @SecurityRequirement(name = "bearerAuth")
@Tag(name = "Usuários", description = "Gestão de usuários do sistema")
class UsuarioController {
    private final AuthService authService;

    @PostMapping
    @Operation(summary = "Criar usuário")
    public ResponseEntity<UsuarioResponse> criar(@Valid @RequestBody UsuarioRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.criarUsuario(req));
    }

    @GetMapping
    @Operation(summary = "Listar usuários")
    public ResponseEntity<List<UsuarioResponse>> listar() {
        return ResponseEntity.ok(authService.listarUsuarios());
    }
}

@RestController @RequestMapping("/api/veiculos")
@RequiredArgsConstructor @SecurityRequirement(name = "bearerAuth")
@Tag(name = "Veículos", description = "Cadastro e controle de veículos da frota")
class VeiculoController {
    private final VeiculoService veiculoService;

    @PostMapping
    @Operation(summary = "Cadastrar veículo")
    public ResponseEntity<VeiculoResponse> criar(@Valid @RequestBody VeiculoRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(veiculoService.criar(req));
    }

    @GetMapping
    @Operation(summary = "Listar todos os veículos")
    public ResponseEntity<List<VeiculoResponse>> listar() {
        return ResponseEntity.ok(veiculoService.listar());
    }

    @GetMapping("/disponiveis")
    @Operation(summary = "Listar veículos disponíveis")
    public ResponseEntity<List<VeiculoResponse>> disponiveis() {
        return ResponseEntity.ok(veiculoService.listarDisponiveis());
    }
}

@RestController @RequestMapping("/api/viagens")
@RequiredArgsConstructor @SecurityRequirement(name = "bearerAuth")
@Tag(name = "Viagens", description = "Controle de viagens com início, rastreamento e finalização")
class ViagemController {
    private final ViagemService viagemService;

    @PostMapping
    @Operation(summary = "Iniciar viagem")
    public ResponseEntity<ViagemResponse> iniciar(@Valid @RequestBody ViagemRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(viagemService.iniciar(req));
    }

    @PatchMapping("/{id}/finalizar")
    @Operation(summary = "Finalizar viagem")
    public ResponseEntity<ViagemResponse> finalizar(@PathVariable Long id,
            @Valid @RequestBody FinalizarViagemRequest req) {
        return ResponseEntity.ok(viagemService.finalizar(id, req));
    }
}

@RestController @RequestMapping("/api/telemetria")
@RequiredArgsConstructor @SecurityRequirement(name = "bearerAuth")
@Tag(name = "Telemetria", description = "Eventos de rastreamento via Kafka + posição atual no Redis")
class TelemetriaController {
    private final TelemetriaService telemetriaService;

    @PostMapping
    @Operation(
        summary = "Enviar evento de telemetria",
        description = "Publica evento no Kafka. O consumer processa e salva no PostgreSQL + Redis + WebSocket. Circuit Breaker protege a chamada."
    )
    public ResponseEntity<Void> enviar(@Valid @RequestBody TelemetriaEvent evento) {
        telemetriaService.receberTelemetria(evento);
        return ResponseEntity.accepted().build();
    }

    @GetMapping("/veiculo/{veiculoId}/posicao-atual")
    @Operation(
        summary = "Posição atual do veículo (Redis cache)",
        description = "Retorna a última posição conhecida do veículo diretamente do Redis (TTL 60s)"
    )
    public ResponseEntity<PosicaoAtualResponse> posicaoAtual(@PathVariable Long veiculoId) {
        return ResponseEntity.ok(telemetriaService.obterPosicaoAtual(veiculoId));
    }
}
