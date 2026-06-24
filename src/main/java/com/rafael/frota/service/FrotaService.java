package com.rafael.frota.service;

import com.rafael.frota.dto.FrotaDTO.*;
import com.rafael.frota.messaging.TelemetriaProducer;
import com.rafael.frota.model.*;
import com.rafael.frota.repository.*;
import com.rafael.frota.security.JwtUtils;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {
    private final UsuarioRepository usuarioRepo;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authManager;
    private final JwtUtils jwtUtils;

    public LoginResponse login(LoginRequest req) {
        authManager.authenticate(new UsernamePasswordAuthenticationToken(req.getEmail(), req.getSenha()));
        Usuario user = usuarioRepo.findByEmail(req.getEmail()).orElseThrow();
        String token = jwtUtils.generate(user.getEmail(), user.getPerfil().name());
        return new LoginResponse(token, user.getNome(), user.getPerfil().name());
    }

    @Transactional
    public UsuarioResponse criarUsuario(UsuarioRequest req) {
        if (usuarioRepo.existsByEmail(req.getEmail()))
            throw new RuntimeException("Email já cadastrado");
        Usuario u = new Usuario();
        u.setNome(req.getNome()); u.setEmail(req.getEmail());
        u.setSenhaHash(encoder.encode(req.getSenha()));
        u.setPerfil(Usuario.Perfil.valueOf(req.getPerfil().toUpperCase()));
        return toResponse(usuarioRepo.save(u));
    }

    public List<UsuarioResponse> listarUsuarios() {
        return usuarioRepo.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    private UsuarioResponse toResponse(Usuario u) {
        UsuarioResponse r = new UsuarioResponse();
        r.setId(u.getId()); r.setNome(u.getNome()); r.setEmail(u.getEmail());
        r.setPerfil(u.getPerfil().name()); r.setAtivo(u.getAtivo()); r.setCriadoEm(u.getCriadoEm());
        return r;
    }
}

@Service
@RequiredArgsConstructor
@Slf4j
class VeiculoService {
    private final VeiculoRepository veiculoRepo;

    @Transactional
    public VeiculoResponse criar(VeiculoRequest req) {
        if (veiculoRepo.existsByPlaca(req.getPlaca()))
            throw new RuntimeException("Placa já cadastrada: " + req.getPlaca());
        Veiculo v = new Veiculo();
        v.setPlaca(req.getPlaca().toUpperCase()); v.setModelo(req.getModelo());
        v.setMarca(req.getMarca()); v.setAno(req.getAno());
        v.setTipo(req.getTipo()); v.setCapacidadeCarga(req.getCapacidadeCarga());
        return toResponse(veiculoRepo.save(v));
    }

    public List<VeiculoResponse> listar() {
        return veiculoRepo.findAll().stream().map(this::toResponse).collect(Collectors.toList());
    }

    public List<VeiculoResponse> listarDisponiveis() {
        return veiculoRepo.findByStatus(Veiculo.StatusVeiculo.DISPONIVEL)
                .stream().map(this::toResponse).collect(Collectors.toList());
    }

    private VeiculoResponse toResponse(Veiculo v) {
        VeiculoResponse r = new VeiculoResponse();
        r.setId(v.getId()); r.setPlaca(v.getPlaca()); r.setModelo(v.getModelo());
        r.setMarca(v.getMarca()); r.setAno(v.getAno()); r.setTipo(v.getTipo());
        r.setKmAtual(v.getKmAtual()); r.setStatus(v.getStatus().name()); r.setCriadoEm(v.getCriadoEm());
        return r;
    }
}

@Service
@RequiredArgsConstructor
@Slf4j
class ViagemService {
    private final ViagemRepository viagemRepo;
    private final VeiculoRepository veiculoRepo;
    private final MotoristaRepository motoristaRepo;

    @Transactional
    public ViagemResponse iniciar(ViagemRequest req) {
        Veiculo veiculo = veiculoRepo.findById(req.getVeiculoId())
                .orElseThrow(() -> new RuntimeException("Veículo não encontrado"));
        if (veiculo.getStatus() != Veiculo.StatusVeiculo.DISPONIVEL)
            throw new RuntimeException("Veículo não está disponível");

        Motorista motorista = motoristaRepo.findById(req.getMotoristaId())
                .orElseThrow(() -> new RuntimeException("Motorista não encontrado"));
        if (motorista.getStatus() != Motorista.StatusMotorista.DISPONIVEL)
            throw new RuntimeException("Motorista não está disponível");

        Viagem viagem = new Viagem();
        viagem.setVeiculoId(req.getVeiculoId()); viagem.setMotoristaId(req.getMotoristaId());
        viagem.setOrigem(req.getOrigem()); viagem.setDestino(req.getDestino());
        viagem.setKmInicio(req.getKmInicio()); viagem.setObservacoes(req.getObservacoes());
        Viagem salva = viagemRepo.save(viagem);

        veiculo.setStatus(Veiculo.StatusVeiculo.EM_VIAGEM);
        veiculo.setMotoristaId(req.getMotoristaId());
        veiculoRepo.save(veiculo);

        motorista.setStatus(Motorista.StatusMotorista.EM_VIAGEM);
        motoristaRepo.save(motorista);

        log.info("Viagem iniciada: id={}, veículo={}, motorista={}", salva.getId(), veiculo.getPlaca(), motorista.getNome());
        return toResponse(salva);
    }

    @Transactional
    public ViagemResponse finalizar(Long id, FinalizarViagemRequest req) {
        Viagem viagem = viagemRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Viagem não encontrada"));

        viagem.setKmFim(req.getKmFim());
        viagem.setStatus(Viagem.StatusViagem.CONCLUIDA);
        viagem.setFinalizadaEm(LocalDateTime.now());
        if (req.getObservacoes() != null) viagem.setObservacoes(req.getObservacoes());

        Veiculo veiculo = veiculoRepo.findById(viagem.getVeiculoId()).orElseThrow();
        veiculo.setStatus(Veiculo.StatusVeiculo.DISPONIVEL);
        veiculo.setKmAtual(req.getKmFim());
        veiculo.setMotoristaId(null);
        veiculoRepo.save(veiculo);

        Motorista motorista = motoristaRepo.findById(viagem.getMotoristaId()).orElseThrow();
        motorista.setStatus(Motorista.StatusMotorista.DISPONIVEL);
        motoristaRepo.save(motorista);

        BigDecimal kmPercorrido = req.getKmFim().subtract(viagem.getKmInicio());
        log.info("Viagem finalizada: id={}, km percorrido={}", id, kmPercorrido);
        return toResponse(viagemRepo.save(viagem));
    }

    private ViagemResponse toResponse(Viagem v) {
        ViagemResponse r = new ViagemResponse();
        r.setId(v.getId()); r.setVeiculoId(v.getVeiculoId()); r.setMotoristaId(v.getMotoristaId());
        r.setOrigem(v.getOrigem()); r.setDestino(v.getDestino());
        r.setKmInicio(v.getKmInicio()); r.setKmFim(v.getKmFim());
        r.setStatus(v.getStatus().name()); r.setIniciadaEm(v.getIniciadaEm()); r.setFinalizadaEm(v.getFinalizadaEm());
        return r;
    }
}

@Service
@RequiredArgsConstructor
@Slf4j
class TelemetriaService {
    private final TelemetriaProducer producer;
    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * Circuit Breaker protege a publicação no Kafka.
     * Se o Kafka estiver indisponível, o fallback salva a posição
     * diretamente no Redis para não perder dados críticos.
     */
    @CircuitBreaker(name = "telemetria", fallbackMethod = "fallbackEnviarTelemetria")
    public void receberTelemetria(TelemetriaEvent evento) {
        evento.setCapturadoEm(LocalDateTime.now());
        producer.enviar(evento);
    }

    public void fallbackEnviarTelemetria(TelemetriaEvent evento, Exception ex) {
        log.error("Circuit Breaker ABERTO para Kafka. Salvando no Redis como fallback. Erro: {}", ex.getMessage());
        String key = "fallback:posicao:veiculo:" + evento.getVeiculoId();
        redisTemplate.opsForValue().set(key, evento, java.time.Duration.ofMinutes(5));
    }

    @SuppressWarnings("unchecked")
    public PosicaoAtualResponse obterPosicaoAtual(Long veiculoId) {
        String key = "posicao:veiculo:" + veiculoId;
        Object cached = redisTemplate.opsForValue().get(key);

        if (cached instanceof TelemetriaEvent evento) {
            PosicaoAtualResponse r = new PosicaoAtualResponse();
            r.setVeiculoId(veiculoId); r.setLatitude(evento.getLatitude());
            r.setLongitude(evento.getLongitude()); r.setVelocidade(evento.getVelocidade());
            r.setIgnicao(evento.getIgnicao()); r.setAtualizadoEm(evento.getCapturadoEm());
            r.setOrigem("REDIS_CACHE");
            return r;
        }

        log.info("Posição não encontrada no Redis para veículo {}", veiculoId);
        throw new RuntimeException("Posição atual não disponível para veículo: " + veiculoId);
    }
}
