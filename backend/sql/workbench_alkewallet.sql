CREATE DATABASE IF NOT EXISTS `alkewallet_MVVM`
  CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;

USE `alkewallet_MVVM`;

DROP TABLE IF EXISTS codex_perm_test;

CREATE TABLE IF NOT EXISTS moneda (
  currency_id INT AUTO_INCREMENT PRIMARY KEY,
  currency_name VARCHAR(80) NOT NULL,
  currency_symbol VARCHAR(12) NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_moneda_name UNIQUE (currency_name),
  CONSTRAINT uq_moneda_symbol UNIQUE (currency_symbol)
);

INSERT INTO moneda (currency_id, currency_name, currency_symbol)
VALUES (1, 'Peso chileno', 'CLP')
ON DUPLICATE KEY UPDATE
  currency_name = VALUES(currency_name),
  currency_symbol = VALUES(currency_symbol);

CREATE TABLE IF NOT EXISTS usuario (
  user_id INT AUTO_INCREMENT PRIMARY KEY,
  nombre VARCHAR(160) NOT NULL,
  correo_electronico VARCHAR(160) NOT NULL,
  password_hash CHAR(64) NOT NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT uq_usuario_correo UNIQUE (correo_electronico)
);

SET @add_password_hash = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE usuario ADD COLUMN password_hash CHAR(64) NULL',
    'SELECT 1'
  )
  FROM information_schema.columns
  WHERE table_schema = DATABASE()
    AND table_name = 'usuario'
    AND column_name = 'password_hash'
);
PREPARE stmt FROM @add_password_hash;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @add_created_at = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE usuario ADD COLUMN created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP',
    'SELECT 1'
  )
  FROM information_schema.columns
  WHERE table_schema = DATABASE()
    AND table_name = 'usuario'
    AND column_name = 'created_at'
);
PREPARE stmt FROM @add_created_at;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @add_updated_at = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE usuario ADD COLUMN updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP',
    'SELECT 1'
  )
  FROM information_schema.columns
  WHERE table_schema = DATABASE()
    AND table_name = 'usuario'
    AND column_name = 'updated_at'
);
PREPARE stmt FROM @add_updated_at;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TEMPORARY TABLE IF NOT EXISTS wallet_migration_accounts (
  user_id INT PRIMARY KEY,
  saldo_clp DECIMAL(12, 0) NOT NULL DEFAULT 0
);

SET @has_wallet_cuenta = (
  SELECT COUNT(*)
  FROM information_schema.tables
  WHERE table_schema = DATABASE()
    AND table_name = 'wallet_cuenta'
);
SET @copy_wallet_accounts = IF(
  @has_wallet_cuenta > 0,
  'INSERT INTO wallet_migration_accounts (user_id, saldo_clp)
   SELECT user_id, GREATEST(COALESCE(saldo_clp, 0), 0)
   FROM wallet_cuenta
   ON DUPLICATE KEY UPDATE saldo_clp = VALUES(saldo_clp)',
  'SELECT 1'
);
PREPARE stmt FROM @copy_wallet_accounts;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_usuario_saldo = (
  SELECT COUNT(*)
  FROM information_schema.columns
  WHERE table_schema = DATABASE()
    AND table_name = 'usuario'
    AND column_name = 'saldo'
);
SET @copy_usuario_saldo = IF(
  @has_usuario_saldo > 0,
  'INSERT INTO wallet_migration_accounts (user_id, saldo_clp)
   SELECT user_id, GREATEST(COALESCE(saldo, 0), 0)
   FROM usuario
   WHERE user_id NOT IN (SELECT user_id FROM wallet_migration_accounts)
   ON DUPLICATE KEY UPDATE saldo_clp = VALUES(saldo_clp)',
  'SELECT 1'
);
PREPARE stmt FROM @copy_usuario_saldo;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @has_contrasena = (
  SELECT COUNT(*)
  FROM information_schema.columns
  WHERE table_schema = DATABASE()
    AND table_name = 'usuario'
    AND column_name = 'contrasena'
);
SET @fill_password_hash = IF(
  @has_contrasena > 0,
  'UPDATE usuario
   SET password_hash = SHA2(contrasena, 256)
   WHERE password_hash IS NULL OR password_hash = ''''',
  'UPDATE usuario
   SET password_hash = SHA2(''123456'', 256)
   WHERE password_hash IS NULL OR password_hash = '''''
);
PREPARE stmt FROM @fill_password_hash;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE usuario
SET correo_electronico = LOWER(TRIM(correo_electronico)),
    nombre = TRIM(nombre),
    password_hash = COALESCE(NULLIF(password_hash, ''), SHA2('123456', 256));

SET @drop_usuario_checks = (
  SELECT GROUP_CONCAT(CONCAT('DROP CHECK `', tc.constraint_name, '`') SEPARATOR ', ')
  FROM information_schema.table_constraints tc
  INNER JOIN information_schema.check_constraints cc
    ON cc.constraint_schema = tc.constraint_schema
   AND cc.constraint_name = tc.constraint_name
  WHERE tc.table_schema = DATABASE()
    AND tc.table_name = 'usuario'
    AND tc.constraint_type = 'CHECK'
    AND (
      cc.check_clause LIKE '%saldo%'
      OR cc.check_clause LIKE '%contrasena%'
      OR cc.check_clause LIKE '%currency_id%'
      OR cc.check_clause LIKE '%fecha_creacion%'
    )
);
SET @sql = IF(@drop_usuario_checks IS NULL, 'SELECT 1', CONCAT('ALTER TABLE usuario ', @drop_usuario_checks));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @drop_usuario_fks = (
  SELECT GROUP_CONCAT(DISTINCT CONCAT('DROP FOREIGN KEY `', constraint_name, '`') SEPARATOR ', ')
  FROM information_schema.key_column_usage
  WHERE table_schema = DATABASE()
    AND table_name = 'usuario'
    AND column_name IN ('currency_id')
    AND referenced_table_name IS NOT NULL
);
SET @sql = IF(@drop_usuario_fks IS NULL, 'SELECT 1', CONCAT('ALTER TABLE usuario ', @drop_usuario_fks));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @drop_usuario_legacy_columns = (
  SELECT GROUP_CONCAT(CONCAT('DROP COLUMN `', column_name, '`') ORDER BY FIELD(column_name, 'contrasena', 'saldo', 'currency_id', 'fecha_creacion') SEPARATOR ', ')
  FROM information_schema.columns
  WHERE table_schema = DATABASE()
    AND table_name = 'usuario'
    AND column_name IN ('contrasena', 'saldo', 'currency_id', 'fecha_creacion')
);
SET @sql = IF(@drop_usuario_legacy_columns IS NULL, 'SELECT 1', CONCAT('ALTER TABLE usuario ', @drop_usuario_legacy_columns));
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

ALTER TABLE usuario
  MODIFY nombre VARCHAR(160) NOT NULL,
  MODIFY correo_electronico VARCHAR(160) NOT NULL,
  MODIFY password_hash CHAR(64) NOT NULL;

SET @email_unique_count = (
  SELECT COUNT(*)
  FROM information_schema.statistics
  WHERE table_schema = DATABASE()
    AND table_name = 'usuario'
    AND column_name = 'correo_electronico'
    AND non_unique = 0
);
SET @add_email_unique = IF(
  @email_unique_count = 0,
  'ALTER TABLE usuario ADD CONSTRAINT uq_usuario_correo UNIQUE (correo_electronico)',
  'SELECT 1'
);
PREPARE stmt FROM @add_email_unique;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

DROP VIEW IF EXISTS wallet_usuario_detalle;
DROP TABLE IF EXISTS wallet_sesion;
DROP TABLE IF EXISTS wallet_transaccion;
DROP TABLE IF EXISTS wallet_cuenta;
DROP TABLE IF EXISTS wallet_usuario;

CREATE TABLE wallet_usuario (
  user_id INT NOT NULL PRIMARY KEY,
  estado ENUM('ACTIVA', 'BLOQUEADA') NOT NULL DEFAULT 'ACTIVA',
  fecha_activacion TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  fecha_bloqueo TIMESTAMP NULL,
  motivo_bloqueo VARCHAR(180) NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_wallet_usuario_usuario
    FOREIGN KEY (user_id) REFERENCES usuario(user_id)
    ON DELETE CASCADE
);

CREATE TABLE wallet_cuenta (
  cuenta_id INT AUTO_INCREMENT PRIMARY KEY,
  user_id INT NOT NULL,
  currency_id INT NOT NULL DEFAULT 1,
  saldo_clp DECIMAL(12, 0) NOT NULL DEFAULT 0,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT uq_wallet_cuenta_user UNIQUE (user_id),
  CONSTRAINT fk_wallet_cuenta_wallet_usuario
    FOREIGN KEY (user_id) REFERENCES wallet_usuario(user_id)
    ON DELETE CASCADE,
  CONSTRAINT fk_wallet_cuenta_moneda
    FOREIGN KEY (currency_id) REFERENCES moneda(currency_id),
  CONSTRAINT chk_wallet_cuenta_saldo_no_negativo CHECK (saldo_clp >= 0)
);

CREATE TABLE wallet_transaccion (
  transaccion_id INT AUTO_INCREMENT PRIMARY KEY,
  from_cuenta_id INT NULL,
  to_cuenta_id INT NULL,
  tipo ENUM('DEPOSIT', 'TRANSFER') NOT NULL,
  monto_clp DECIMAL(12, 0) NOT NULL,
  currency_id INT NOT NULL DEFAULT 1,
  nota VARCHAR(255) NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_wallet_transaccion_from_cuenta
    FOREIGN KEY (from_cuenta_id) REFERENCES wallet_cuenta(cuenta_id)
    ON DELETE RESTRICT,
  CONSTRAINT fk_wallet_transaccion_to_cuenta
    FOREIGN KEY (to_cuenta_id) REFERENCES wallet_cuenta(cuenta_id)
    ON DELETE RESTRICT,
  CONSTRAINT fk_wallet_transaccion_moneda
    FOREIGN KEY (currency_id) REFERENCES moneda(currency_id),
  CONSTRAINT chk_wallet_transaccion_monto_positivo CHECK (monto_clp > 0),
  CONSTRAINT chk_wallet_transaccion_participantes CHECK (
    (tipo = 'DEPOSIT' AND from_cuenta_id IS NULL AND to_cuenta_id IS NOT NULL)
    OR
    (tipo = 'TRANSFER' AND from_cuenta_id IS NOT NULL AND to_cuenta_id IS NOT NULL AND from_cuenta_id <> to_cuenta_id)
  ),
  INDEX idx_wallet_transaccion_from_cuenta (from_cuenta_id),
  INDEX idx_wallet_transaccion_to_cuenta (to_cuenta_id),
  INDEX idx_wallet_transaccion_created_at (created_at)
);

CREATE TABLE wallet_sesion (
  session_id CHAR(36) NOT NULL PRIMARY KEY,
  user_id INT NOT NULL,
  token_hash CHAR(64) NOT NULL,
  expires_at DATETIME NOT NULL,
  revoked_at DATETIME NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uq_wallet_sesion_token UNIQUE (token_hash),
  CONSTRAINT fk_wallet_sesion_usuario
    FOREIGN KEY (user_id) REFERENCES usuario(user_id)
    ON DELETE CASCADE,
  INDEX idx_wallet_sesion_user (user_id),
  INDEX idx_wallet_sesion_expires (expires_at)
);

INSERT INTO usuario (nombre, correo_electronico, password_hash)
VALUES
  ('Valentina Alvarez', 'valentina@alke.cl', SHA2('123456', 256)),
  ('Javier Perez', 'javier@alke.cl', SHA2('123456', 256)),
  ('Camila Rojas', 'camila@alke.cl', SHA2('123456', 256)),
  ('Diego Morales', 'diego@alke.cl', SHA2('123456', 256)),
  ('Fernanda Silva', 'fernanda@alke.cl', SHA2('123456', 256)),
  ('Matias Torres', 'matias@alke.cl', SHA2('123456', 256)),
  ('Isidora Castro', 'isidora@alke.cl', SHA2('123456', 256)),
  ('Benjamin Vargas', 'benjamin@alke.cl', SHA2('123456', 256)),
  ('Antonia Herrera', 'antonia@alke.cl', SHA2('123456', 256)),
  ('Tomas Fuentes', 'tomas@alke.cl', SHA2('123456', 256))
ON DUPLICATE KEY UPDATE
  nombre = VALUES(nombre),
  password_hash = VALUES(password_hash);

INSERT INTO wallet_usuario (user_id, estado, created_at)
SELECT user_id, 'ACTIVA', COALESCE(created_at, CURRENT_TIMESTAMP)
FROM usuario
ON DUPLICATE KEY UPDATE
  estado = VALUES(estado);

INSERT INTO wallet_cuenta (user_id, currency_id, saldo_clp)
SELECT u.user_id,
       1,
       COALESCE(
         b.saldo_clp,
         CASE u.correo_electronico
           WHEN 'valentina@alke.cl' THEN 124500
           WHEN 'javier@alke.cl' THEN 87000
           WHEN 'camila@alke.cl' THEN 215300
           WHEN 'diego@alke.cl' THEN 56000
           WHEN 'fernanda@alke.cl' THEN 349900
           WHEN 'matias@alke.cl' THEN 78000
           WHEN 'isidora@alke.cl' THEN 142000
           WHEN 'benjamin@alke.cl' THEN 99000
           WHEN 'antonia@alke.cl' THEN 187500
           WHEN 'tomas@alke.cl' THEN 63000
           ELSE 0
         END
       )
FROM usuario u
LEFT JOIN wallet_migration_accounts b ON b.user_id = u.user_id
ON DUPLICATE KEY UPDATE
  saldo_clp = VALUES(saldo_clp),
  currency_id = VALUES(currency_id);

INSERT INTO wallet_transaccion (from_cuenta_id, to_cuenta_id, tipo, monto_clp, currency_id, nota)
SELECT NULL, cuenta_id, 'DEPOSIT', saldo_clp, currency_id, 'Saldo inicial normalizado'
FROM wallet_cuenta
WHERE saldo_clp > 0;

CREATE OR REPLACE VIEW wallet_usuario_detalle AS
SELECT
  wu.user_id,
  u.nombre,
  u.correo_electronico,
  u.password_hash,
  wu.estado,
  wu.fecha_activacion,
  wu.fecha_bloqueo,
  wu.motivo_bloqueo,
  c.cuenta_id,
  c.saldo_clp,
  c.currency_id,
  wu.created_at,
  wu.updated_at
FROM wallet_usuario wu
INNER JOIN usuario u ON u.user_id = wu.user_id
LEFT JOIN wallet_cuenta c ON c.user_id = wu.user_id;
