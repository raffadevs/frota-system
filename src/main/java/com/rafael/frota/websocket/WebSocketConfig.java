package com.rafael.frota.websocket;

import com.rafael.frota.dto.FrotaDTO.TelemetriaEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.config.annotation.*;

/**
 * WebSocket STOMP para rastreamento em tempo real.
 * Clientes se inscrevem em /topic/veiculo/{id} e recebem
 * atualizações de posição automaticamente via Kafka → WebSocket.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic");
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/ws/frota")
                .setAllowedOriginPatterns("*")
                .withSockJS();
    }
}

@Component
@RequiredArgsConstructor
@Slf4j
class FrotaWebSocketPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    public void publicarPosicao(TelemetriaEvent evento) {
        String destino = "/topic/veiculo/" + evento.getVeiculoId();
        messagingTemplate.convertAndSend(destino, evento);
        log.debug("WebSocket: posição publicada para veículo {}", evento.getVeiculoId());
    }

    public void publicarAlerta(Long veiculoId, String tipo, String mensagem) {
        messagingTemplate.convertAndSend("/topic/alertas", 
                java.util.Map.of("veiculoId", veiculoId, "tipo", tipo, "mensagem", mensagem));
        log.info("WebSocket: alerta publicado - veículo={}, tipo={}", veiculoId, tipo);
    }
}
