package com.rafael.frota;

import com.rafael.frota.dto.FrotaDTO.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.containers.KafkaContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Testes de integração com Testcontainers.
 * Sobe PostgreSQL e Kafka reais em containers Docker durante os testes,
 * garantindo fidelidade com o ambiente de produção.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Testcontainers
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class FrotaIntegrationTest {

    @Container
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:15")
            .withDatabaseName("frotadb_test")
            .withUsername("rafael")
            .withPassword("rafael123");

    @Container
    static KafkaContainer kafka = new KafkaContainer(DockerImageName.parse("confluentinc/cp-kafka:7.5.0"));

    @Autowired
    private TestRestTemplate restTemplate;

    private static String adminToken;

    @BeforeAll
    static void setup() {
        System.setProperty("spring.datasource.url", postgres.getJdbcUrl());
        System.setProperty("spring.datasource.username", postgres.getUsername());
        System.setProperty("spring.datasource.password", postgres.getPassword());
        System.setProperty("spring.kafka.bootstrap-servers", kafka.getBootstrapServers());
    }

    @Test
    @Order(1)
    @DisplayName("Admin padrão deve conseguir fazer login")
    void adminDeveLogar() {
        LoginRequest req = new LoginRequest();
        req.setEmail("admin@frota.com");
        req.setSenha("admin123");

        ResponseEntity<LoginResponse> response = restTemplate.postForEntity(
                "/api/auth/login", req, LoginResponse.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertNotNull(response.getBody().getToken());
        assertEquals("ADMIN", response.getBody().getPerfil());

        adminToken = response.getBody().getToken();
    }

    @Test
    @Order(2)
    @DisplayName("Deve cadastrar veículo com sucesso")
    void deveCadastrarVeiculo() {
        VeiculoRequest req = new VeiculoRequest();
        req.setPlaca("ABC1D23"); req.setModelo("Sprinter");
        req.setMarca("Mercedes"); req.setAno(2023); req.setTipo("VAN");

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken);

        ResponseEntity<VeiculoResponse> response = restTemplate.exchange(
                "/api/veiculos", HttpMethod.POST,
                new HttpEntity<>(req, headers), VeiculoResponse.class);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("ABC1D23", response.getBody().getPlaca());
        assertEquals("DISPONIVEL", response.getBody().getStatus());
    }

    @Test
    @Order(3)
    @DisplayName("Não deve aceitar placa duplicada")
    void naoDeveAceitarPlacaDuplicada() {
        VeiculoRequest req = new VeiculoRequest();
        req.setPlaca("ABC1D23"); req.setModelo("Outro"); req.setMarca("Outra"); req.setAno(2020); req.setTipo("VAN");

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken);

        ResponseEntity<String> response = restTemplate.exchange(
                "/api/veiculos", HttpMethod.POST,
                new HttpEntity<>(req, headers), String.class);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
    }

    @Test
    @Order(4)
    @DisplayName("Deve listar veículos disponíveis")
    void deveListarVeiculosDisponiveis() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(adminToken);

        ResponseEntity<VeiculoResponse[]> response = restTemplate.exchange(
                "/api/veiculos/disponiveis", HttpMethod.GET,
                new HttpEntity<>(headers), VeiculoResponse[].class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertTrue(response.getBody().length > 0);
    }
}
