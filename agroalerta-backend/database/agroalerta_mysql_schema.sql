-- =====================================================================
-- AgroAlerta · modelo de datos MySQL (propuesta para el backend Spring Boot)
-- Datos ficticios de "Agrícola FRUTIS". Compatible con MySQL 8 / MariaDB 10.5+.
-- Los enums se guardan como VARCHAR (+ CHECK) para usar @Enumerated(EnumType.STRING)
-- en JPA sin problemas con ddl-auto=validate. Los valores coinciden con los enums
-- de la app Kotlin (Severity, AlertType, AlertStatus, ActuatorKind).
-- =====================================================================

CREATE DATABASE IF NOT EXISTS agroalerta
  CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE agroalerta;

-- ---------- Seguridad / roles ----------
-- Las contraseñas NUNCA van en claro: password_hash = BCrypt.
-- Los usuarios de prueba se crean al arrancar el backend (CommandLineRunner + BCryptPasswordEncoder).
CREATE TABLE usuario (
  id            BIGINT       NOT NULL AUTO_INCREMENT,
  username      VARCHAR(50)  NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  nombre        VARCHAR(100) NOT NULL,
  telefono      VARCHAR(20)  NULL,
  rol           VARCHAR(20)  NOT NULL,
  activo        BOOLEAN      NOT NULL DEFAULT TRUE,
  creado_en     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_usuario_username (username),
  CONSTRAINT ck_usuario_rol CHECK (rol IN ('TECNICO','SUPERVISOR','GERENTE'))
) ENGINE=InnoDB;

-- Token FCM para notificaciones push de alertas críticas
CREATE TABLE dispositivo (
  id             BIGINT       NOT NULL AUTO_INCREMENT,
  usuario_id     BIGINT       NOT NULL,
  fcm_token      VARCHAR(255) NOT NULL,
  plataforma     VARCHAR(10)  NOT NULL DEFAULT 'ANDROID',
  actualizado_en DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_dispositivo_token (fcm_token),
  CONSTRAINT fk_dispositivo_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
) ENGINE=InnoDB;

-- ---------- Predio ----------
-- Un "cuartel" o la estación principal (bombas + estanque)
CREATE TABLE estacion (
  id     BIGINT      NOT NULL AUTO_INCREMENT,
  codigo VARCHAR(10) NOT NULL,
  nombre VARCHAR(80) NOT NULL,
  tipo   VARCHAR(10) NOT NULL DEFAULT 'CUARTEL',
  orden  INT         NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uq_estacion_codigo (codigo),
  CONSTRAINT ck_estacion_tipo CHECK (tipo IN ('CUARTEL','PRINCIPAL'))
) ENGINE=InnoDB;

-- Catálogo de las 6 mediciones + rango "bueno". Fuera de rango => estado MALO.
-- Es lo que permite al servidor calcular BUENO/MALO para el técnico.
CREATE TABLE parametro_sensor (
  codigo    VARCHAR(30)  NOT NULL,
  nombre    VARCHAR(60)  NOT NULL,
  unidad    VARCHAR(10)  NOT NULL,
  decimales INT          NOT NULL DEFAULT 0,
  min_ok    DECIMAL(8,2) NULL,
  max_ok    DECIMAL(8,2) NULL,
  PRIMARY KEY (codigo)
) ENGINE=InnoDB;

-- Una fila = una toma de las 6 mediciones de una estación (calza 1:1 con las tarjetas de Inicio).
-- "Lectura actual" = la fila más reciente; "historial" = las anteriores.
CREATE TABLE lectura (
  id               BIGINT       NOT NULL AUTO_INCREMENT,
  estacion_id      BIGINT       NOT NULL,
  tomada_en        DATETIME     NOT NULL,
  humedad_suelo    DECIMAL(5,1) NOT NULL,
  temperatura      DECIMAL(5,1) NOT NULL,
  humedad_relativa DECIMAL(5,1) NOT NULL,
  radiacion_solar  DECIMAL(7,1) NOT NULL,
  nivel_estanque   DECIMAL(5,1) NOT NULL,
  caudal           DECIMAL(6,1) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_lectura_estacion_tiempo (estacion_id, tomada_en),
  CONSTRAINT fk_lectura_estacion FOREIGN KEY (estacion_id) REFERENCES estacion (id)
) ENGINE=InnoDB;

-- Estado operativo de cada sensor de cada estacion (lo cambia el tecnico).
CREATE TABLE estado_sensor (
  id              BIGINT      NOT NULL AUTO_INCREMENT,
  estacion_id     BIGINT      NOT NULL,
  codigo_sensor   VARCHAR(30) NOT NULL,
  estado          VARCHAR(15) NOT NULL DEFAULT 'OK',
  actualizado_en  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  actualizado_por VARCHAR(50) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uq_estado_sensor (estacion_id, codigo_sensor),
  CONSTRAINT fk_estado_sensor_estacion FOREIGN KEY (estacion_id) REFERENCES estacion (id),
  CONSTRAINT ck_estado_sensor CHECK (estado IN ('OK','EN_MANTENCION','ERROR'))
) ENGINE=InnoDB;

CREATE TABLE actuador (
  id             BIGINT      NOT NULL AUTO_INCREMENT,
  estacion_id    BIGINT      NOT NULL,
  nombre         VARCHAR(80) NOT NULL,
  tipo           VARCHAR(15) NOT NULL,
  activo         BOOLEAN     NOT NULL DEFAULT FALSE,
  actualizado_en DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  KEY ix_actuador_estacion (estacion_id),
  CONSTRAINT fk_actuador_estacion FOREIGN KEY (estacion_id) REFERENCES estacion (id),
  CONSTRAINT ck_actuador_tipo CHECK (tipo IN ('VALVULA','BOMBA','ANTIHELADA'))
) ENGINE=InnoDB;

-- ---------- Alertas y trazabilidad ----------
CREATE TABLE alerta (
  id           BIGINT       NOT NULL AUTO_INCREMENT,
  estacion_id  BIGINT       NOT NULL,
  tipo         VARCHAR(20)  NOT NULL,
  severidad    VARCHAR(15)  NOT NULL,
  titulo       VARCHAR(120) NOT NULL,
  mensaje      VARCHAR(500) NOT NULL,
  estado       VARCHAR(12)  NOT NULL DEFAULT 'PENDIENTE',
  detectada_en DATETIME     NOT NULL,
  atendida_en  DATETIME     NULL,
  PRIMARY KEY (id),
  KEY ix_alerta_filtro (severidad, estado, detectada_en),
  KEY ix_alerta_estacion (estacion_id, detectada_en),
  CONSTRAINT fk_alerta_estacion FOREIGN KEY (estacion_id) REFERENCES estacion (id),
  CONSTRAINT ck_alerta_tipo CHECK (tipo IN ('HELADA','FUGA','NIVEL_AGUA','HUMEDAD_SUELO','RIEGO')),
  CONSTRAINT ck_alerta_sev CHECK (severidad IN ('CRITICA','ADVERTENCIA','INFORMATIVA')),
  CONSTRAINT ck_alerta_estado CHECK (estado IN ('PENDIENTE','ATENDIDA'))
) ENGINE=InnoDB;

-- Quién hizo qué y cuándo (trazabilidad exigida por el caso).
-- fecha_dispositivo = momento real del toque, aunque se haya enviado después por falta de cobertura.
-- UNIQUE evita duplicados cuando la app reintenta el envío.
CREATE TABLE accion_alerta (
  id                BIGINT      NOT NULL AUTO_INCREMENT,
  alerta_id         BIGINT      NOT NULL,
  usuario_id        BIGINT      NOT NULL,
  accion            VARCHAR(20) NOT NULL DEFAULT 'ACEPTADA',
  fecha_dispositivo DATETIME    NOT NULL,
  fecha_servidor    DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (id),
  UNIQUE KEY uq_accion (alerta_id, usuario_id, accion),
  KEY ix_accion_usuario (usuario_id, fecha_servidor),
  CONSTRAINT fk_accion_alerta  FOREIGN KEY (alerta_id)  REFERENCES alerta (id),
  CONSTRAINT fk_accion_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
) ENGINE=InnoDB;

-- =====================================================================
-- Datos de ejemplo (calzan con las pantallas de Figma)
-- Los rangos "bueno" son valores de partida a validar con ASTI.
-- =====================================================================
INSERT INTO estacion (codigo, nombre, tipo, orden) VALUES
  ('C1', 'Cuartel 1 · Sur',        'CUARTEL',   1),
  ('C2', 'Cuartel 2 · Este',       'CUARTEL',   2),
  ('C3', 'Cuartel 3 · Norte',      'CUARTEL',   3),
  ('C4', 'Cuartel 4 · Oeste',      'CUARTEL',   4),
  ('EP', 'Bombas de impulsión',    'PRINCIPAL', 5);

INSERT INTO parametro_sensor (codigo, nombre, unidad, decimales, min_ok, max_ok) VALUES
  ('HUMEDAD_SUELO',    'Humedad suelo',    '%',    0, 40,   85),
  ('TEMPERATURA',      'Temperatura',      '°C',   1, 2,    35),
  ('HUMEDAD_RELATIVA', 'Humedad relativa', '%',    0, 30,   95),
  ('RADIACION_SOLAR',  'Radiación solar',  'W/m²', 0, 0,    1100),
  ('NIVEL_ESTANQUE',   'Nivel estanque',   '%',    0, 45,   100),
  ('CAUDAL',           'Caudal',           'L/s',  1, 10,   25);

-- Última lectura de cada cuartel (Cuartel 3 = valores del Figma; el estanque en 42 % queda "MALO")
INSERT INTO lectura (estacion_id, tomada_en, humedad_suelo, temperatura, humedad_relativa, radiacion_solar, nivel_estanque, caudal)
SELECT id, UTC_TIMESTAMP(),
       CASE codigo WHEN 'C1' THEN 58 WHEN 'C2' THEN 63 WHEN 'C3' THEN 67 ELSE 61 END,
       CASE codigo WHEN 'C1' THEN 14.1 WHEN 'C2' THEN 13.2 WHEN 'C3' THEN 12.4 ELSE 13.8 END,
       CASE codigo WHEN 'C1' THEN 76 WHEN 'C2' THEN 79 WHEN 'C3' THEN 81 ELSE 77 END,
       CASE codigo WHEN 'C1' THEN 310 WHEN 'C2' THEN 280 WHEN 'C3' THEN 245 ELSE 295 END,
       42, 18.6
FROM estacion WHERE tipo = 'CUARTEL';

INSERT INTO actuador (estacion_id, nombre, tipo, activo)
SELECT id, CONCAT('Electroválvula ', RIGHT(codigo,1), '-A'), 'VALVULA', TRUE  FROM estacion WHERE tipo = 'CUARTEL'
UNION ALL
SELECT id, CONCAT('Electroválvula ', RIGHT(codigo,1), '-B'), 'VALVULA', FALSE FROM estacion WHERE tipo = 'CUARTEL'
UNION ALL
SELECT id, CONCAT('Anti-heladas cuartel ', RIGHT(codigo,1)), 'ANTIHELADA', (codigo = 'C3') FROM estacion WHERE tipo = 'CUARTEL'
UNION ALL
SELECT id, 'Bomba de impulsión principal', 'BOMBA', TRUE FROM estacion WHERE codigo = 'EP';

INSERT INTO alerta (estacion_id, tipo, severidad, titulo, mensaje, estado, detectada_en, atendida_en)
VALUES
  ((SELECT id FROM estacion WHERE codigo='C3'), 'HELADA', 'CRITICA', 'Riesgo severo de helada',
   'Temperatura proyectada bajo 0 °C en las próximas horas. Verifique el sistema anti-heladas del cuartel.',
   'PENDIENTE', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 4 MINUTE), NULL),
  ((SELECT id FROM estacion WHERE codigo='EP'), 'FUGA', 'CRITICA', 'Fuga / obstrucción detectada',
   'Caudal fuera de rango en la estación principal.',
   'ATENDIDA', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 22 HOUR), DATE_SUB(UTC_TIMESTAMP(), INTERVAL 21 HOUR)),
  ((SELECT id FROM estacion WHERE codigo='EP'), 'NIVEL_AGUA', 'ADVERTENCIA', 'Nivel de estanque bajo',
   'El nivel del estanque principal bajó del umbral de advertencia (45 %).',
   'PENDIENTE', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 55 MINUTE), NULL);

-- Todos los sensores parten en estado OK
INSERT INTO estado_sensor (estacion_id, codigo_sensor, estado, actualizado_por)
SELECT e.id, p.codigo, 'OK', 'sistema' FROM estacion e CROSS JOIN parametro_sensor p;
