-- Usuários do sistema
CREATE TABLE IF NOT EXISTS usuarios (
    id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(100) NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    senha_hash VARCHAR(255) NOT NULL,
    perfil VARCHAR(20) NOT NULL DEFAULT 'OPERADOR',
    ativo BOOLEAN NOT NULL DEFAULT TRUE,
    criado_em TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Motoristas
CREATE TABLE IF NOT EXISTS motoristas (
    id BIGSERIAL PRIMARY KEY,
    usuario_id BIGINT REFERENCES usuarios(id),
    nome VARCHAR(100) NOT NULL,
    cnh VARCHAR(20) UNIQUE NOT NULL,
    categoria_cnh VARCHAR(5) NOT NULL,
    validade_cnh DATE NOT NULL,
    telefone VARCHAR(20),
    status VARCHAR(20) NOT NULL DEFAULT 'DISPONIVEL',
    criado_em TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Veículos
CREATE TABLE IF NOT EXISTS veiculos (
    id BIGSERIAL PRIMARY KEY,
    placa VARCHAR(10) UNIQUE NOT NULL,
    modelo VARCHAR(100) NOT NULL,
    marca VARCHAR(50) NOT NULL,
    ano INTEGER NOT NULL,
    tipo VARCHAR(30) NOT NULL,
    capacidade_carga DECIMAL(10,2),
    km_atual DECIMAL(10,2) NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'DISPONIVEL',
    motorista_id BIGINT REFERENCES motoristas(id),
    criado_em TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Rotas / Viagens
CREATE TABLE IF NOT EXISTS viagens (
    id BIGSERIAL PRIMARY KEY,
    veiculo_id BIGINT NOT NULL REFERENCES veiculos(id),
    motorista_id BIGINT NOT NULL REFERENCES motoristas(id),
    origem VARCHAR(255) NOT NULL,
    destino VARCHAR(255) NOT NULL,
    km_inicio DECIMAL(10,2) NOT NULL,
    km_fim DECIMAL(10,2),
    status VARCHAR(20) NOT NULL DEFAULT 'EM_ANDAMENTO',
    iniciada_em TIMESTAMP NOT NULL DEFAULT NOW(),
    finalizada_em TIMESTAMP,
    observacoes TEXT
);

-- Eventos de telemetria (histórico de posições)
CREATE TABLE IF NOT EXISTS telemetria (
    id BIGSERIAL PRIMARY KEY,
    veiculo_id BIGINT NOT NULL REFERENCES veiculos(id),
    viagem_id BIGINT REFERENCES viagens(id),
    latitude DECIMAL(10,8) NOT NULL,
    longitude DECIMAL(11,8) NOT NULL,
    velocidade DECIMAL(5,2),
    ignicao BOOLEAN NOT NULL DEFAULT TRUE,
    bateria DECIMAL(5,2),
    capturado_em TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Alertas
CREATE TABLE IF NOT EXISTS alertas (
    id BIGSERIAL PRIMARY KEY,
    veiculo_id BIGINT NOT NULL REFERENCES veiculos(id),
    tipo VARCHAR(30) NOT NULL,
    mensagem TEXT NOT NULL,
    resolvido BOOLEAN NOT NULL DEFAULT FALSE,
    criado_em TIMESTAMP NOT NULL DEFAULT NOW()
);

-- Relatório de quilometragem (gerado pelo Spring Batch)
CREATE TABLE IF NOT EXISTS relatorio_km (
    id BIGSERIAL PRIMARY KEY,
    veiculo_id BIGINT NOT NULL REFERENCES veiculos(id),
    mes_referencia VARCHAR(7) NOT NULL,
    km_total DECIMAL(10,2) NOT NULL DEFAULT 0,
    qtd_viagens INTEGER NOT NULL DEFAULT 0,
    media_velocidade DECIMAL(5,2),
    gerado_em TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE(veiculo_id, mes_referencia)
);

-- Índices de performance
CREATE INDEX IF NOT EXISTS idx_telemetria_veiculo ON telemetria(veiculo_id, capturado_em DESC);
CREATE INDEX IF NOT EXISTS idx_viagens_veiculo ON viagens(veiculo_id);
CREATE INDEX IF NOT EXISTS idx_alertas_veiculo ON alertas(veiculo_id, resolvido);

-- Admin padrão (senha: admin123)
INSERT INTO usuarios (nome, email, senha_hash, perfil) VALUES
('Administrador', 'admin@frota.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lh7y', 'ADMIN')
ON CONFLICT DO NOTHING;
