-- =============================================================================
-- LabReserva - Banco de Dados MySQL 8 (Requisito J01)
-- =============================================================================
-- Senha de teste de todos os usuarios abaixo: senha123
-- Hash BCrypt ($2a$10$...) gerado com jBCrypt (nunca versionar senhas reais).
-- =============================================================================

DROP TABLE IF EXISTS reservas;
DROP TABLE IF EXISTS laboratorios;
DROP TABLE IF EXISTS usuarios;

CREATE TABLE usuarios (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    nome        VARCHAR(120) NOT NULL,
    email       VARCHAR(180) NOT NULL,
    senha_hash  VARCHAR(100) NOT NULL,
    perfil      VARCHAR(20)  NOT NULL,
    CONSTRAINT uk_usuarios_email UNIQUE (email),
    CONSTRAINT ck_usuarios_perfil CHECK (perfil IN ('ALUNO', 'PROFESSOR', 'ADMIN'))
);

CREATE TABLE laboratorios (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    codigo      VARCHAR(20)  NOT NULL,
    nome        VARCHAR(120) NOT NULL,
    capacidade  INT          NOT NULL,
    recursos    VARCHAR(255) NOT NULL,
    ativo       BOOLEAN      NOT NULL DEFAULT TRUE,
    CONSTRAINT uk_laboratorios_codigo UNIQUE (codigo),
    CONSTRAINT ck_laboratorios_capacidade CHECK (capacidade >= 1)
);

CREATE TABLE reservas (
    id                BIGINT AUTO_INCREMENT PRIMARY KEY,
    laboratorio_id    BIGINT       NOT NULL,
    usuario_id        BIGINT       NOT NULL,
    data              DATE         NOT NULL,
    hora_inicio       INT          NOT NULL,
    hora_fim          INT          NOT NULL,
    participantes     INT          NOT NULL,
    finalidade        VARCHAR(200) NOT NULL,
    status            VARCHAR(20)  NOT NULL,
    criada_em         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    grupo_recorrencia VARCHAR(64)  NULL,
    CONSTRAINT fk_reservas_laboratorio FOREIGN KEY (laboratorio_id) REFERENCES laboratorios (id),
    CONSTRAINT fk_reservas_usuario     FOREIGN KEY (usuario_id)     REFERENCES usuarios (id),
    CONSTRAINT ck_reservas_horario     CHECK (hora_inicio >= 7 AND hora_fim <= 23 AND hora_fim > hora_inicio),
    CONSTRAINT ck_reservas_part        CHECK (participantes >= 1),
    CONSTRAINT ck_reservas_status      CHECK (status IN ('PENDENTE', 'CONFIRMADA', 'RECUSADA', 'CANCELADA'))
);

-- -----------------------------------------------------------------------------
-- Dados de teste: 1 administrador, 2 professores, 3 alunos (senha: senha123)
-- -----------------------------------------------------------------------------
INSERT INTO usuarios (nome, email, senha_hash, perfil) VALUES
('Carlos Administrador', 'admin@ifsp.edu.br', '$2a$10$N9qo8uLOickgx2ZMRZoMyeWri8jNSgHgUwtBhm4p9SbM.JUdcYO4G', 'ADMIN'),
('Prof. Ana Paula', 'ana.prof@ifsp.edu.br', '$2a$10$N9qo8uLOickgx2ZMRZoMyeWri8jNSgHgUwtBhm4p9SbM.JUdcYO4G', 'PROFESSOR'),
('Prof. Marcos Lima', 'marcos.prof@ifsp.edu.br', '$2a$10$N9qo8uLOickgx2ZMRZoMyeWri8jNSgHgUwtBhm4p9SbM.JUdcYO4G', 'PROFESSOR'),
('Endrew Gomes', 'endrew.aluno@ifsp.edu.br', '$2a$10$N9qo8uLOickgx2ZMRZoMyeWri8jNSgHgUwtBhm4p9SbM.JUdcYO4G', 'ALUNO'),
('Iago Silva', 'iago.aluno@ifsp.edu.br', '$2a$10$N9qo8uLOickgx2ZMRZoMyeWri8jNSgHgUwtBhm4p9SbM.JUdcYO4G', 'ALUNO'),
('Felipe Souza', 'felipe.aluno@ifsp.edu.br', '$2a$10$N9qo8uLOickgx2ZMRZoMyeWri8jNSgHgUwtBhm4p9SbM.JUdcYO4G', 'ALUNO');

-- -----------------------------------------------------------------------------
-- Dados de teste: 4 laboratorios (sendo 1 inativo: LAB04)
-- -----------------------------------------------------------------------------
INSERT INTO laboratorios (codigo, nome, capacidade, recursos, ativo) VALUES
('LAB01', 'Laboratorio de Desenvolvimento Web', 30, '30 PCs i7, Projetor 4K, Lousa Digital', TRUE),
('LAB02', 'Laboratorio de Banco de Dados', 25, '25 PCs, Servidor MySQL/Oracle local, Projetor', TRUE),
('LAB03', 'Laboratorio de Redes e Sistemas', 40, '40 PCs, Racks Cisco, Bancada Linux', TRUE),
('LAB04', 'Laboratorio de Manutencao (Em Reforma)', 20, '20 Bancadas de Hardware, Osciloscopios', FALSE);

-- -----------------------------------------------------------------------------
-- Dados de teste: reservas passadas e futuras em todos os 4 status
-- (Datas calculadas em dias uteis relativos a data atual)
-- -----------------------------------------------------------------------------
INSERT INTO reservas (laboratorio_id, usuario_id, data, hora_inicio, hora_fim, participantes, finalidade, status, grupo_recorrencia) VALUES
-- Reservas passadas (todos os status)
(1, 2, DATE_ADD(CURRENT_DATE, INTERVAL (CASE WHEN DAYOFWEEK(CURRENT_DATE) = 2 THEN 7 ELSE MOD(9 - DAYOFWEEK(CURRENT_DATE), 7) END - 14) DAY), 8, 10, 24, 'Aula pratica de Servlets e JDBC', 'CONFIRMADA', NULL),
(2, 4, DATE_ADD(CURRENT_DATE, INTERVAL (CASE WHEN DAYOFWEEK(CURRENT_DATE) = 2 THEN 7 ELSE MOD(9 - DAYOFWEEK(CURRENT_DATE), 7) END - 13) DAY), 14, 16, 10, 'Estudo em grupo para prova de Web 2', 'PENDENTE', NULL),
(3, 5, DATE_ADD(CURRENT_DATE, INTERVAL (CASE WHEN DAYOFWEEK(CURRENT_DATE) = 2 THEN 7 ELSE MOD(9 - DAYOFWEEK(CURRENT_DATE), 7) END - 12) DAY), 19, 21, 15, 'Treino de configuracao de roteadores', 'RECUSADA', NULL),
(1, 6, DATE_ADD(CURRENT_DATE, INTERVAL (CASE WHEN DAYOFWEEK(CURRENT_DATE) = 2 THEN 7 ELSE MOD(9 - DAYOFWEEK(CURRENT_DATE), 7) END - 11) DAY), 10, 12, 8, 'Revisao de projeto integrador', 'CANCELADA', NULL),

-- Reservas futuras (todos os status; apenas 1 ativa futura para o aluno 4 para permitir testes de limite)
(1, 2, DATE_ADD(CURRENT_DATE, INTERVAL (CASE WHEN DAYOFWEEK(CURRENT_DATE) = 2 THEN 7 ELSE MOD(9 - DAYOFWEEK(CURRENT_DATE), 7) END) DAY), 8, 10, 28, 'Aula de Padroes Web com JSTL', 'CONFIRMADA', 'REC-SEED-01'),
(1, 2, DATE_ADD(CURRENT_DATE, INTERVAL (CASE WHEN DAYOFWEEK(CURRENT_DATE) = 2 THEN 7 ELSE MOD(9 - DAYOFWEEK(CURRENT_DATE), 7) END + 7) DAY), 8, 10, 28, 'Aula de Padroes Web com JSTL', 'CONFIRMADA', 'REC-SEED-01'),
(1, 4, DATE_ADD(CURRENT_DATE, INTERVAL (CASE WHEN DAYOFWEEK(CURRENT_DATE) = 2 THEN 7 ELSE MOD(9 - DAYOFWEEK(CURRENT_DATE), 7) END) DAY), 14, 16, 12, 'Desenvolvimento do trabalho LabReserva', 'PENDENTE', NULL),
(2, 5, DATE_ADD(CURRENT_DATE, INTERVAL (CASE WHEN DAYOFWEEK(CURRENT_DATE) = 2 THEN 7 ELSE MOD(9 - DAYOFWEEK(CURRENT_DATE), 7) END + 1) DAY), 16, 18, 18, 'Oficina de modelagem SQL e indices', 'PENDENTE', NULL),
(2, 3, DATE_ADD(CURRENT_DATE, INTERVAL (CASE WHEN DAYOFWEEK(CURRENT_DATE) = 2 THEN 7 ELSE MOD(9 - DAYOFWEEK(CURRENT_DATE), 7) END + 2) DAY), 19, 22, 22, 'Aula de administracao de bancos', 'CONFIRMADA', NULL),
(3, 6, DATE_ADD(CURRENT_DATE, INTERVAL (CASE WHEN DAYOFWEEK(CURRENT_DATE) = 2 THEN 7 ELSE MOD(9 - DAYOFWEEK(CURRENT_DATE), 7) END + 3) DAY), 9, 11, 14, 'Simulado de redes TCP/IP', 'RECUSADA', NULL),
(1, 5, DATE_ADD(CURRENT_DATE, INTERVAL (CASE WHEN DAYOFWEEK(CURRENT_DATE) = 2 THEN 7 ELSE MOD(9 - DAYOFWEEK(CURRENT_DATE), 7) END + 4) DAY), 13, 15, 6, 'Monitoria de programacao web', 'CANCELADA', NULL);
