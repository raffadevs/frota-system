# 🚛 Frota System — Controle de Frota Nível Especialista

Sistema de rastreamento e controle de frota em tempo real com stack completa de nível production-ready. Integra Kafka para ingestão de telemetria, Redis para posição atual, WebSocket para rastreamento ao vivo, Circuit Breaker para resiliência, Spring Batch para relatórios e Testcontainers para testes de integração reais.

---

## 🏗️ Arquitetura

```
Dispositivo GPS (veículo)
        │
        ▼ POST /api/telemetria
┌──────────────────────────────────────────────────────────────┐
│                     Frota System API                         │
│                                                              │
│  TelemetriaController                                        │
│        │                                                     │
│        ▼ @CircuitBreaker(name="telemetria")                  │
│  TelemetriaService ──────────────── FALLBACK ──▶ Redis       │
│        │                            (Kafka down)             │
│        ▼                                                     │
│  KafkaProducer ──▶ [frota.telemetria] (3 partições)          │
│                              │                               │
│                    KafkaConsumer                             │
│                         │                                    │
│            ┌────────────┼────────────┐                       │
│            ▼            ▼            ▼                       │
│       PostgreSQL      Redis        WebSocket                 │
│       (histórico)  (posição TTL  /topic/veiculo/{id}         │
│                      60 segundos)                            │
│                                                              │
│  Spring Batch ──▶ Relatório KM por veículo/mês              │
│  Testcontainers ──▶ Testes com PostgreSQL + Kafka reais      │
└──────────────────────────────────────────────────────────────┘
```

---

## 🚀 Tecnologias

| Tecnologia | Uso |
|---|---|
| Java 17 | Linguagem |
| Spring Boot 3.2 | Framework |
| Apache Kafka | Ingestão de eventos de telemetria (3 partições) |
| Spring WebSocket / STOMP | Rastreamento em tempo real |
| Redis | Posição atual dos veículos (TTL 60s) |
| Resilience4j | Circuit Breaker na publicação Kafka |
| Spring Batch | Relatório de quilometragem mensal |
| Spring Security + JWT | Autenticação com perfis (ADMIN/GESTOR/OPERADOR) |
| PostgreSQL 15 | Histórico de telemetria e viagens |
| Docker + Docker Compose | Stack completa com um comando |
| Testcontainers | Testes de integração com containers reais |
| Spring Actuator | Health check + métricas do Circuit Breaker |

---

## 📋 Funcionalidades

- ✅ Cadastro de usuários com perfis (ADMIN, GESTOR, OPERADOR)
- ✅ Cadastro e controle de motoristas (CNH, validade, status)
- ✅ Cadastro de veículos com controle de KM e status
- ✅ Início e finalização de viagens com atualização automática de status
- ✅ Telemetria via Kafka com processamento em pipeline
- ✅ Posição atual dos veículos em Redis (TTL 60s)
- ✅ Rastreamento em tempo real via WebSocket/STOMP
- ✅ Geração automática de alertas (velocidade, bateria)
- ✅ Circuit Breaker com fallback para Redis se Kafka cair
- ✅ Spring Batch para relatório de KM por veículo/mês
- ✅ Testes de integração com Testcontainers (PostgreSQL + Kafka reais)
- ✅ Kafka UI em http://localhost:8090

---

## ▶️ Como executar

```bash
git clone https://github.com/raffadevs/frota-system.git
cd frota-system
docker-compose up --build
```

| Serviço | URL |
|---|---|
| API + Swagger | http://localhost:8080/swagger-ui.html |
| Kafka UI | http://localhost:8090 |
| Actuator / Health | http://localhost:8080/actuator/health |
| Circuit Breaker | http://localhost:8080/actuator/circuitbreakers |

**Login padrão:** `admin@frota.com / admin123`

---

## 🔁 Fluxo de Telemetria

```
POST /api/telemetria
  │
  ▼
Circuit Breaker verifica saúde do Kafka
  │
  ├── Kafka UP   → KafkaProducer.send() [async, CompletableFuture]
  │                    │
  │                    ▼ tópico: frota.telemetria
  │               KafkaConsumer.processar()
  │                    ├── Salva no PostgreSQL (histórico)
  │                    ├── Atualiza Redis "posicao:veiculo:{id}" (TTL 60s)
  │                    ├── Analisa alertas (velocidade > 120, bateria < 20%)
  │                    └── WebSocket → /topic/veiculo/{id}
  │
  └── Kafka DOWN → FALLBACK: salva no Redis "fallback:posicao:veiculo:{id}"
```

---

## 🧪 Testes

```bash
./mvnw test
```
Os testes sobem containers reais de PostgreSQL e Kafka via Testcontainers.

---

## 👤 Autor

**Rafael Martins** — Desenvolvedor Backend Java  
[Workana](https://www.workana.com) | [GitHub](https://github.com/raffadevs)
