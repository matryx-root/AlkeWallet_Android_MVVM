USE `alkewallet_MVVM`;

DROP TABLE IF EXISTS codex_perm_test;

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

GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, DROP, ALTER, INDEX, REFERENCES, EXECUTE, CREATE VIEW, SHOW VIEW
ON `alkewallet_MVVM`.*
TO 'alkewallet_app'@'localhost';

GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, DROP, ALTER, INDEX, REFERENCES, EXECUTE, CREATE VIEW, SHOW VIEW
ON `alkewallet_MVVM`.*
TO 'alkewallet_app'@'127.0.0.1';

FLUSH PRIVILEGES;

SELECT 'wallet_usuario_detalle creada y codex_perm_test eliminado' AS resultado;
