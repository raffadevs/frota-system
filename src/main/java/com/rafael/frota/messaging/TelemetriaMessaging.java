package com.rafael.frota.messaging;

import com.rafael.frota.dto.FrotaDTO.*;
import com.rafael.frota.model.*;
import com.rafael.frota.repository.*;
import com.rafael.frota.websocket.FrotaWebSocketPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;

/**
 * Producer de telemetria com confirmação assíncrona.
 * Utiliza send() com CompletableFuture para não bloquear a thread principal.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class TelemetriaProducer {

    private final KafkaTemplate<String, TelemetriaEvent> kafkaTemplate;

    @Value("${app.kafka.topic.telemetria}")
    private String topicTelemetria;

    public void enviar(TelemetriaEvent evento) {
        String key = "veiculo-" + evento.getVeiculoId();

        CompletableFuture<SendResult<String, TelemetriaEvent>> future =
                kafkaTemplate.send(topicTelemetria, key, evento);

        future.whenComplete((result, ex) -> {
            if (ex != null) {
                log.error("Falha ao enviar telemetria para Kafka: veiculoId={}, erro={}",
                        evento.getVeiculoId(), ex.getMessage());
            } else {
                log.debug("Telemetria enviada: veiculoId={}, offset={}",
                        evento.getVeiculoId(),
                        result.getRecordMetadata().offset());
            }
        });
    }
}

/**
 * Consumer de telemetria com processamento em pipeline:
 * Kafka → Persistência no PostgreSQL
 *       → Cache Redis (posição atual, TTL 60s)
 *       → Análise de alertas
 *       → WebSocket (broadcast para clientes conectados)
 */
@Component
@RequiredArgsConstructor
@Slf4j
class TelemetriaConsumer {

    private final TelemetriaRepository telemetriaRepo;
    private final AlertaRepository alertaRepo;
    private final RedisTemplate<String, Object> redisTemplate;
    private final FrotaWebSocketPublisher wsPublisher;

    @KafkaListener(topics = "${app.kafka.topic.telemetria}", groupId = "${spring.kafka.consumer.group-id}")
    @Transactional
    public void processar(TelemetriaEvent evento) {
        log.info("Telemetria recebida do Kafka: veiculoId={}, lat={}, lon={}",
                evento.getVeiculoId(), evento.getLatitude(), evento.getLongitude());

        // 1. Persistir no PostgreSQL
        Telemetria telemetria = new Telemetria();
        telemetria.setVeiculoId(evento.getVeiculoId());
        telemetria.setViagemId(evento.getViagemId());
        telemetria.setLatitude(evento.getLatitude());
        telemetria.setLongitude(evento.getLongitude());
        telemetria.setVelocidade(evento.getVelocidade());
        telemetria.setIgnicao(evento.getIgnicao());
        telemetria.setBateria(evento.getBateria());
        telemetriaRepo.save(telemetria);

        // 2. Atualizar posição no Redis (TTL 60 segundos)
        String redisKey = "posicao:veiculo:" + evento.getVeiculoId();
        redisTemplate.opsForValue().set(redisKey, evento, Duration.ofSeconds(60));

        // 3. Analisar alertas
        analisarAlertas(evento);

        // 4. Broadcast via WebSocket
        wsPublisher.publicarPosicao(evento);
    }

    private void analisarAlertas(TelemetriaEvent evento) {
        if (evento.getVelocidade() != null && evento.getVelocidade().doubleValue() > 120) {
            gerarAlerta(evento.getVeiculoId(), Alerta.VELOCIDADE_EXCESSIVA,
                    String.format("Velocidade excessiva detectada: %.1f km/h", evento.getVelocidade()));
        }

        if (evento.getBateria() != null && evento.getBateria().doubleValue() < 20) {
            gerarAlerta(evento.getVeiculoId(), Alerta.BATERIA_BAIXA,
                    String.format("Bateria baixa: %.1f%%", evento.getBateria()));
        }
    }

    private void gerarAlerta(Long veiculoId, String tipo, String mensagem) {
        Alerta alerta = new Alerta();
        alerta.setVeiculoId(veiculoId);
        alerta.setTipo(tipo);
        alerta.setMensagem(mensagem);
        alertaRepo.save(alerta);
        wsPublisher.publicarAlerta(veiculoId, tipo, mensagem);
        log.warn("Alerta gerado: veiculoId={}, tipo={}, mensagem={}", veiculoId, tipo, mensagem);
    }
}
