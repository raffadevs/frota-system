package com.rafael.frota.batch;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.*;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.*;
import org.springframework.batch.item.database.JdbcBatchItemWriter;
import org.springframework.batch.item.database.JdbcCursorItemReader;
import org.springframework.batch.item.database.builder.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;

import javax.sql.DataSource;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class RelatorioKmBatchConfig {

    private final JobRepository jobRepository;
    private final PlatformTransactionManager transactionManager;
    private final DataSource dataSource;
    private final JdbcTemplate jdbc;

    @Bean
    public Job relatorioKmJob() {
        return new JobBuilder("relatorioKmJob", jobRepository)
                .start(relatorioKmStep())
                .build();
    }

    @Bean
    public Step relatorioKmStep() {
        return new StepBuilder("relatorioKmStep", jobRepository)
                .<VeiculoItem, RelatorioKmItem>chunk(5, transactionManager)
                .reader(veiculoReader())
                .processor(relatorioProcessor(null))
                .writer(relatorioWriter())
                .listener(new StepExecutionListener() {
                    @Override
                    public void beforeStep(StepExecution se) {
                        log.info("=== BATCH: Gerando relatório de KM rodado ===");
                    }
                    @Override
                    public ExitStatus afterStep(StepExecution se) {
                        log.info("=== BATCH: {} relatórios gerados ===", se.getWriteCount());
                        return ExitStatus.COMPLETED;
                    }
                })
                .build();
    }

    @Bean
    public JdbcCursorItemReader<VeiculoItem> veiculoReader() {
        return new JdbcCursorItemReaderBuilder<VeiculoItem>()
                .name("veiculoReader")
                .dataSource(dataSource)
                .sql("SELECT id, placa, km_atual FROM veiculos WHERE status != 'INATIVO'")
                .rowMapper((rs, rn) -> {
                    VeiculoItem i = new VeiculoItem();
                    i.setId(rs.getLong("id"));
                    i.setPlaca(rs.getString("placa"));
                    i.setKmAtual(rs.getBigDecimal("km_atual"));
                    return i;
                })
                .build();
    }

    @Bean
    @StepScope
    public ItemProcessor<VeiculoItem, RelatorioKmItem> relatorioProcessor(
            @Value("#{jobParameters['mesReferencia']}") String mesReferencia) {
        return veiculo -> {
            String mes = mesReferencia != null ? mesReferencia :
                    LocalDateTime.now().minusMonths(1).getYear() + "-" +
                    String.format("%02d", LocalDateTime.now().minusMonths(1).getMonthValue());

            BigDecimal kmTotal = jdbc.queryForObject(
                "SELECT COALESCE(SUM(km_fim - km_inicio), 0) FROM viagens " +
                "WHERE veiculo_id = ? AND status = 'CONCLUIDA' AND TO_CHAR(finalizada_em, 'YYYY-MM') = ?",
                BigDecimal.class, veiculo.getId(), mes);

            Long qtdViagens = jdbc.queryForObject(
                "SELECT COUNT(*) FROM viagens WHERE veiculo_id = ? AND status = 'CONCLUIDA' AND TO_CHAR(finalizada_em, 'YYYY-MM') = ?",
                Long.class, veiculo.getId(), mes);

            log.info("Relatório: placa={}, mês={}, km={}, viagens={}", veiculo.getPlaca(), mes, kmTotal, qtdViagens);

            RelatorioKmItem r = new RelatorioKmItem();
            r.setVeiculoId(veiculo.getId());
            r.setMesReferencia(mes);
            r.setKmTotal(kmTotal);
            r.setQtdViagens(qtdViagens != null ? qtdViagens.intValue() : 0);
            return r;
        };
    }

    @Bean
    public JdbcBatchItemWriter<RelatorioKmItem> relatorioWriter() {
        return new JdbcBatchItemWriterBuilder<RelatorioKmItem>()
                .dataSource(dataSource)
                .sql("INSERT INTO relatorio_km (veiculo_id, mes_referencia, km_total, qtd_viagens) " +
                     "VALUES (:veiculoId, :mesReferencia, :kmTotal, :qtdViagens) " +
                     "ON CONFLICT (veiculo_id, mes_referencia) DO UPDATE SET " +
                     "km_total = EXCLUDED.km_total, qtd_viagens = EXCLUDED.qtd_viagens")
                .beanMapped()
                .build();
    }

    @lombok.Data public static class VeiculoItem { private Long id; private String placa; private BigDecimal kmAtual; }
    @lombok.Data public static class RelatorioKmItem { private Long veiculoId; private String mesReferencia; private BigDecimal kmTotal; private Integer qtdViagens; }
}
