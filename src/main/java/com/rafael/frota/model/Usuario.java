package com.rafael.frota.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.*;

@Entity @Table(name = "usuarios") @Data @NoArgsConstructor
public class Usuario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable = false) private String nome;
    @Column(unique = true, nullable = false) private String email;
    @Column(name = "senha_hash", nullable = false) private String senhaHash;
    @Enumerated(EnumType.STRING) private Perfil perfil = Perfil.OPERADOR;
    private Boolean ativo = true;
    @Column(name = "criado_em") private LocalDateTime criadoEm = LocalDateTime.now();
    public enum Perfil { ADMIN, GESTOR, OPERADOR }
}

@Entity @Table(name = "motoristas") @Data @NoArgsConstructor
class Motorista {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "usuario_id") private Long usuarioId;
    @Column(nullable = false) private String nome;
    @Column(unique = true, nullable = false) private String cnh;
    @Column(name = "categoria_cnh", nullable = false) private String categoriaCnh;
    @Column(name = "validade_cnh", nullable = false) private LocalDate validadeCnh;
    private String telefone;
    @Enumerated(EnumType.STRING) private StatusMotorista status = StatusMotorista.DISPONIVEL;
    @Column(name = "criado_em") private LocalDateTime criadoEm = LocalDateTime.now();
    public enum StatusMotorista { DISPONIVEL, EM_VIAGEM, FERIAS, INATIVO }
}

@Entity @Table(name = "veiculos") @Data @NoArgsConstructor
class Veiculo {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(unique = true, nullable = false) private String placa;
    @Column(nullable = false) private String modelo;
    @Column(nullable = false) private String marca;
    @Column(nullable = false) private Integer ano;
    @Column(nullable = false) private String tipo;
    @Column(name = "capacidade_carga") private BigDecimal capacidadeCarga;
    @Column(name = "km_atual", nullable = false) private BigDecimal kmAtual = BigDecimal.ZERO;
    @Enumerated(EnumType.STRING) private StatusVeiculo status = StatusVeiculo.DISPONIVEL;
    @Column(name = "motorista_id") private Long motoristaId;
    @Column(name = "criado_em") private LocalDateTime criadoEm = LocalDateTime.now();
    public enum StatusVeiculo { DISPONIVEL, EM_VIAGEM, MANUTENCAO, INATIVO }
}

@Entity @Table(name = "viagens") @Data @NoArgsConstructor
class Viagem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "veiculo_id", nullable = false) private Long veiculoId;
    @Column(name = "motorista_id", nullable = false) private Long motoristaId;
    @Column(nullable = false) private String origem;
    @Column(nullable = false) private String destino;
    @Column(name = "km_inicio", nullable = false) private BigDecimal kmInicio;
    @Column(name = "km_fim") private BigDecimal kmFim;
    @Enumerated(EnumType.STRING) private StatusViagem status = StatusViagem.EM_ANDAMENTO;
    @Column(name = "iniciada_em") private LocalDateTime iniciadaEm = LocalDateTime.now();
    @Column(name = "finalizada_em") private LocalDateTime finalizadaEm;
    private String observacoes;
    public enum StatusViagem { EM_ANDAMENTO, CONCLUIDA, CANCELADA }
}

@Entity @Table(name = "telemetria") @Data @NoArgsConstructor
class Telemetria {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "veiculo_id", nullable = false) private Long veiculoId;
    @Column(name = "viagem_id") private Long viagemId;
    @Column(nullable = false, precision = 10, scale = 8) private BigDecimal latitude;
    @Column(nullable = false, precision = 11, scale = 8) private BigDecimal longitude;
    private BigDecimal velocidade;
    private Boolean ignicao = true;
    private BigDecimal bateria;
    @Column(name = "capturado_em") private LocalDateTime capturadoEm = LocalDateTime.now();
}

@Entity @Table(name = "alertas") @Data @NoArgsConstructor
class Alerta {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name = "veiculo_id", nullable = false) private Long veiculoId;
    @Column(nullable = false) private String tipo;
    @Column(nullable = false) private String mensagem;
    private Boolean resolvido = false;
    @Column(name = "criado_em") private LocalDateTime criadoEm = LocalDateTime.now();
    public static final String VELOCIDADE_EXCESSIVA = "VELOCIDADE_EXCESSIVA";
    public static final String SAIDA_ROTA = "SAIDA_ROTA";
    public static final String BATERIA_BAIXA = "BATERIA_BAIXA";
    public static final String IGNICAO_SUSPEITA = "IGNICAO_SUSPEITA";
}
