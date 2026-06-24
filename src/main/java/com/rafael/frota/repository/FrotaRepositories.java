package com.rafael.frota.repository;

import com.rafael.frota.model.*;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.*;

@Repository public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByEmail(String email);
    boolean existsByEmail(String email);
}

@Repository interface MotoristaRepository extends JpaRepository<Motorista, Long> {
    Optional<Motorista> findByCnh(String cnh);
    List<Motorista> findByStatus(Motorista.StatusMotorista status);
}

@Repository interface VeiculoRepository extends JpaRepository<Veiculo, Long> {
    Optional<Veiculo> findByPlaca(String placa);
    List<Veiculo> findByStatus(Veiculo.StatusVeiculo status);
    boolean existsByPlaca(String placa);
}

@Repository interface ViagemRepository extends JpaRepository<Viagem, Long> {
    List<Viagem> findByVeiculoIdAndStatus(Long veiculoId, Viagem.StatusViagem status);
    Optional<Viagem> findByVeiculoIdAndStatus(Long veiculoId, Viagem.StatusViagem status, org.springframework.data.domain.Sort sort);

    @Query("SELECT v FROM Viagem v WHERE v.veiculoId = :veiculoId ORDER BY v.iniciadaEm DESC")
    List<Viagem> findByVeiculoIdOrderByIniciadaEmDesc(Long veiculoId);
}

@Repository interface TelemetriaRepository extends JpaRepository<Telemetria, Long> {
    List<Telemetria> findByVeiculoIdOrderByCapturadoEmDesc(Long veiculoId, org.springframework.data.domain.Pageable pageable);
}

@Repository interface AlertaRepository extends JpaRepository<Alerta, Long> {
    List<Alerta> findByVeiculoIdAndResolvidoFalse(Long veiculoId);
    List<Alerta> findByResolvidoFalseOrderByCriadoEmDesc();
}
