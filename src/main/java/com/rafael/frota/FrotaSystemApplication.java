package com.rafael.frota;

import com.rafael.frota.batch.RelatorioKmBatchConfig;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.*;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.serializer.*;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Duration;
import java.util.Map;

@SpringBootApplication
@EnableCaching
public class FrotaSystemApplication {
    public static void main(String[] args) {
        SpringApplication.run(FrotaSystemApplication.class, args);
    }

    @Bean
    public OpenAPI openAPI() {
        return new OpenAPI()
                .info(new Info().title("Frota System API").version("1.0.0")
                        .description("Sistema de Controle de Frota — Nível Especialista. " +
                                "Kafka + Redis + WebSocket + Circuit Breaker + Spring Batch + Docker"))
                .components(new Components().addSecuritySchemes("bearerAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP)
                                .scheme("bearer").bearerFormat("JWT")));
    }

    @Bean
    public RedisTemplate<String, Object> redisTemplate(RedisConnectionFactory factory) {
        RedisTemplate<String, Object> t = new RedisTemplate<>();
        t.setConnectionFactory(factory);
        t.setKeySerializer(new StringRedisSerializer());
        t.setValueSerializer(new GenericJackson2JsonRedisSerializer());
        return t;
    }

    @Bean
    public RedisCacheManager cacheManager(RedisConnectionFactory factory) {
        return RedisCacheManager.builder(factory)
                .cacheDefaults(RedisCacheConfiguration.defaultCacheConfig().entryTtl(Duration.ofMinutes(5)))
                .build();
    }
}

@RestController
@RequestMapping("/api/batch")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Batch Jobs", description = "Spring Batch para relatório de km por veículo")
class BatchController {
    private final JobLauncher jobLauncher;
    private final Job relatorioKmJob;

    @PostMapping("/relatorio-km")
    @Operation(summary = "Gerar relatório de KM por veículo",
               description = "Processa todas as viagens do mês e gera relatório de quilometragem por veículo")
    public ResponseEntity<Map<String, Object>> gerarRelatorio(
            @RequestParam(defaultValue = "") String mesReferencia) throws Exception {
        JobParameters params = new JobParametersBuilder()
                .addString("mesReferencia", mesReferencia)
                .addLong("timestamp", System.currentTimeMillis())
                .toJobParameters();
        JobExecution exec = jobLauncher.run(relatorioKmJob, params);
        return ResponseEntity.ok(Map.of(
                "jobId", exec.getJobId(),
                "status", exec.getStatus().toString(),
                "mensagem", "Relatório de KM sendo processado"
        ));
    }
}
