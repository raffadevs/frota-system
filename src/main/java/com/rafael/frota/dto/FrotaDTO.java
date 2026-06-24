package com.rafael.frota.dto;

import jakarta.validation.constraints.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.*;

public class FrotaDTO {

    @Data public static class LoginRequest {
        @NotBlank private String email;
        @NotBlank private String senha;
    }

    @Data public static class LoginResponse {
        private String token; private String nome; private String perfil;
        public LoginResponse(String token, String nome, String perfil) {
            this.token = token; this.nome = nome; this.perfil = perfil;
        }
    }

    @Data public static class UsuarioRequest {
        @NotBlank private String nome;
        @NotBlank @Email private String email;
        @NotBlank @Size(min = 6) private String senha;
        private String perfil = "OPERADOR";
    }

    @Data public static class UsuarioResponse {
        private Long id; private String nome; private String email;
        private String perfil; private Boolean ativo; private LocalDateTime criadoEm;
    }

    @Data public static class MotoristaRequest {
        @NotBlank private String nome;
        @NotBlank private String cnh;
        @NotBlank private String categoriaCnh;
        @NotNull private LocalDate validadeCnh;
        private String telefone;
    }

    @Data public static class MotoristaResponse {
        private Long id; private String nome; private String cnh;
        private String categoriaCnh; private LocalDate validadeCnh;
        private String telefone; private String status;
    }

    @Data public static class VeiculoRequest {
        @NotBlank private String placa;
        @NotBlank private String modelo;
        @NotBlank private String marca;
        @NotNull @Min(1900) private Integer ano;
        @NotBlank private String tipo;
        private BigDecimal capacidadeCarga;
    }

    @Data public static class VeiculoResponse {
        private Long id; private String placa; private String modelo;
        private String marca; private Integer ano; private String tipo;
        private BigDecimal kmAtual; private String status; private LocalDateTime criadoEm;
    }

    @Data public static class ViagemRequest {
        @NotNull private Long veiculoId;
        @NotNull private Long motoristaId;
        @NotBlank private String origem;
        @NotBlank private String destino;
        @NotNull private BigDecimal kmInicio;
        private String observacoes;
    }

    @Data public static class ViagemResponse {
        private Long id; private Long veiculoId; private Long motoristaId;
        private String origem; private String destino; private BigDecimal kmInicio;
        private BigDecimal kmFim; private String status;
        private LocalDateTime iniciadaEm; private LocalDateTime finalizadaEm;
    }

    @Data public static class TelemetriaEvent {
        private Long veiculoId; private Long viagemId;
        private BigDecimal latitude; private BigDecimal longitude;
        private BigDecimal velocidade; private Boolean ignicao;
        private BigDecimal bateria; private LocalDateTime capturadoEm;
    }

    @Data public static class PosicaoAtualResponse {
        private Long veiculoId; private String placa;
        private BigDecimal latitude; private BigDecimal longitude;
        private BigDecimal velocidade; private Boolean ignicao;
        private LocalDateTime atualizadoEm; private String origem;
    }

    @Data public static class AlertaResponse {
        private Long id; private Long veiculoId; private String tipo;
        private String mensagem; private Boolean resolvido; private LocalDateTime criadoEm;
    }

    @Data public static class FinalizarViagemRequest {
        @NotNull private BigDecimal kmFim;
        private String observacoes;
    }
}
