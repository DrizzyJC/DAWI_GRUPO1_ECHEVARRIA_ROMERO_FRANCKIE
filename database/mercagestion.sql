CREATE DATABASE IF NOT EXISTS mercagestion CHARACTER SET utf8mb4;
USE mercagestion;
CREATE TABLE rol (
  id     BIGINT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(30) NOT NULL UNIQUE
);
CREATE TABLE usuario (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  username        VARCHAR(40)  NOT NULL UNIQUE,
  password_hash   VARCHAR(100) NOT NULL,
  nombre_completo VARCHAR(120) NOT NULL,
  activo          BOOLEAN      NOT NULL DEFAULT TRUE,
  rol_id          BIGINT       NOT NULL,
  CONSTRAINT fk_usuario_rol FOREIGN KEY (rol_id) REFERENCES rol (id)
);
CREATE TABLE socio (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  dni            CHAR(8)     NOT NULL UNIQUE,
  nombres        VARCHAR(80) NOT NULL,
  apellidos      VARCHAR(80) NOT NULL,
  telefono       VARCHAR(15),
  correo         VARCHAR(100),
  direccion      VARCHAR(150),
  estado         VARCHAR(10) NOT NULL DEFAULT 'ACTIVO',
  fecha_registro DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE TABLE puesto (
  id               BIGINT AUTO_INCREMENT PRIMARY KEY,
  codigo           VARCHAR(20) NOT NULL UNIQUE,
  sector           VARCHAR(40),
  rubro            VARCHAR(60),
  area_m2          DECIMAL(6,2),
  estado           VARCHAR(12) NOT NULL DEFAULT 'ACTIVO',
  tipo_propietario VARCHAR(12) NOT NULL,
  socio_id         BIGINT NULL,
  CONSTRAINT fk_puesto_socio FOREIGN KEY (socio_id) REFERENCES socio (id),
  CONSTRAINT ck_puesto_dueno CHECK (
    (tipo_propietario = 'SOCIO'      AND socio_id IS NOT NULL) OR
    (tipo_propietario = 'ASOCIACION' AND socio_id IS NULL))
);
CREATE TABLE motivo_cobro (
  id          BIGINT AUTO_INCREMENT PRIMARY KEY,
  nombre      VARCHAR(80) NOT NULL UNIQUE,
  descripcion VARCHAR(200),
  activo      BOOLEAN NOT NULL DEFAULT TRUE
);
CREATE TABLE lote_carga (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  tipo           VARCHAR(20) NOT NULL,
  nombre_archivo VARCHAR(150),
  fecha_hora     DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  total_items    INT NOT NULL DEFAULT 0,
  total_importe  DECIMAL(12,2) NOT NULL DEFAULT 0,
  usuario_id     BIGINT NOT NULL,
  CONSTRAINT fk_lote_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
);
CREATE TABLE deuda (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  puesto_id     BIGINT NOT NULL,
  fecha_emision DATE   NOT NULL,
  observacion   VARCHAR(200),
  lote_id       BIGINT NULL,
  usuario_id    BIGINT NOT NULL,
  CONSTRAINT fk_deuda_puesto  FOREIGN KEY (puesto_id)  REFERENCES puesto (id),
  CONSTRAINT fk_deuda_lote    FOREIGN KEY (lote_id)    REFERENCES lote_carga (id),
  CONSTRAINT fk_deuda_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id)
);
CREATE TABLE item_deuda (
  id              BIGINT AUTO_INCREMENT PRIMARY KEY,
  deuda_id        BIGINT NOT NULL,
  motivo_cobro_id BIGINT NOT NULL,
  descripcion     VARCHAR(150),
  importe         DECIMAL(10,2) NOT NULL,
  estado          VARCHAR(10) NOT NULL DEFAULT 'PENDIENTE',
  version         BIGINT NOT NULL DEFAULT 0,
  CONSTRAINT fk_item_deuda  FOREIGN KEY (deuda_id) REFERENCES deuda (id),
  CONSTRAINT fk_item_motivo FOREIGN KEY (motivo_cobro_id)
    REFERENCES motivo_cobro (id),
  CONSTRAINT ck_item_importe CHECK (importe > 0),
  CONSTRAINT ck_item_estado  CHECK (estado IN ('PENDIENTE','PAGADO','ANULADO'))
);
CREATE TABLE pago (
  id            BIGINT AUTO_INCREMENT PRIMARY KEY,
  fecha_hora    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  total         DECIMAL(12,2) NOT NULL,
  medio_pago    VARCHAR(15) NOT NULL,
  nro_operacion VARCHAR(30),
  socio_id      BIGINT NULL,
  usuario_id    BIGINT NOT NULL,
  CONSTRAINT fk_pago_socio   FOREIGN KEY (socio_id)   REFERENCES socio (id),
  CONSTRAINT fk_pago_usuario FOREIGN KEY (usuario_id) REFERENCES usuario (id),
  CONSTRAINT ck_pago_total   CHECK (total > 0)
);
CREATE TABLE pago_item (
  id             BIGINT AUTO_INCREMENT PRIMARY KEY,
  pago_id        BIGINT NOT NULL,
  item_deuda_id  BIGINT NOT NULL UNIQUE,
  importe_pagado DECIMAL(10,2) NOT NULL,
  CONSTRAINT fk_pi_pago FOREIGN KEY (pago_id)       REFERENCES pago (id),
  CONSTRAINT fk_pi_item FOREIGN KEY (item_deuda_id) REFERENCES item_deuda (id)
);
CREATE INDEX idx_puesto_socio ON puesto (socio_id);
CREATE INDEX idx_deuda_puesto ON deuda (puesto_id);
CREATE INDEX idx_item_deuda   ON item_deuda (deuda_id);
CREATE INDEX idx_item_estado  ON item_deuda (estado);
CREATE INDEX idx_pago_fecha   ON pago (fecha_hora);
INSERT INTO rol (nombre) VALUES ('ADMINISTRADOR'), ('CAJERO');
