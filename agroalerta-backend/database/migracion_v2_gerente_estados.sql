-- =====================================================================
-- AgroAlerta · MIGRACION para una base que ya existe (version anterior)
-- Agrega: rol GERENTE, la tabla estado_sensor y la columna usuario.telefono (alertas por SMS).
-- Ejecutar UNA sola vez, ANTES de arrancar el backend nuevo.
-- Si prefieres empezar de cero, ejecuta en su lugar agroalerta_mysql_schema.sql
-- (esa opcion borra los datos: hay que hacer DROP DATABASE agroalerta; antes).
-- =====================================================================
USE agroalerta;

-- 1) Permitir el rol GERENTE
ALTER TABLE usuario DROP CHECK ck_usuario_rol;
ALTER TABLE usuario ADD CONSTRAINT ck_usuario_rol CHECK (rol IN ('TECNICO','SUPERVISOR','GERENTE'));

-- 2) Estado operativo de los sensores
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

-- 3) Celular de cada usuario para recibir alertas por SMS (opcional)
ALTER TABLE usuario ADD COLUMN telefono VARCHAR(20) NULL AFTER nombre;

-- 4) Todos los sensores existentes parten en OK
INSERT INTO estado_sensor (estacion_id, codigo_sensor, estado, actualizado_por)
SELECT e.id, p.codigo, 'OK', 'sistema' FROM estacion e CROSS JOIN parametro_sensor p;
